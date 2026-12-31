const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nyart_1";
const BOB_UID = "bob_nyart_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Desenho Fofo",
    width: 1080,
    height: 1080,
    backgroundType: "WHITE",
    backgroundColor: -1,
    layerCount: 1,
    thumbnailBase64: "iVBORw0KGgoAAAANSUhEUg==",
    createdAt: now,
    updatedAt: now,
  };
}

function validLayerPayload(uid, projectId, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    projectId,
    name: "Camada 1",
    orderIndex: 0,
    visible: true,
    locked: false,
    opacity: 1.0,
    imageBase64: "iVBORw0KGgoAAAANSUhEUg==",
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write projects or layers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
});

test("Owner can create, list, update, and delete own projects and layers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const projectRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");

  // Create project (no @DocumentId 'id' field)
  await assertSucceeds(projectRef.set(validProjectPayload(ALICE_UID, created)));

  // List own projects (mirrors FirestoreSyncRepository.observeCloudProjects)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  // Partial update preserving immutable createdAt & userId
  await assertSucceeds(
    projectRef.update({
      name: "Desenho Renomeado",
      layerCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create layer under existing parent project
  const layerRef = projectRef.collection("layers").doc("layer_1");
  await assertSucceeds(layerRef.set(validLayerPayload(ALICE_UID, "proj_1", created)));

  // List layers under own project
  await assertSucceeds(projectRef.collection("layers").get());

  // Partial layer update
  await assertSucceeds(
    layerRef.update({
      name: "Lineart",
      opacity: 0.85,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete layer & project
  await assertSucceeds(layerRef.delete());
  await assertSucceeds(projectRef.delete());
});

test("Cross-user access to projects and layers is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const projectRef = db.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj");
    await projectRef.set(validProjectPayload(BOB_UID));
    await projectRef.collection("layers").doc("layer_1").set(validLayerPayload(BOB_UID, "bob_proj"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProj = aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj");

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(bobProj.get());
  await assertFails(bobProj.update({ name: "Hack", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobProj.delete());
  await assertFails(bobProj.collection("layers").doc("layer_1").get());
});

test("Rejects shadow fields, future timestamps, orphan layers, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const projectRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_sec");

  // Shadow field / extra @DocumentId 'id' field rejected on create
  await assertFails(
    projectRef.set({
      ...validProjectPayload(ALICE_UID, created),
      id: "proj_sec",
    })
  );

  // Future timestamp rejected
  await assertFails(
    projectRef.set(validProjectPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Orphan layer without parent project rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("non_existent_proj")
      .collection("layers")
      .doc("layer_orphan")
      .set(validLayerPayload(ALICE_UID, "non_existent_proj", created))
  );

  // Valid create, then attempt to mutate immutable createdAt or inject ghost field
  await assertSucceeds(projectRef.set(validProjectPayload(ALICE_UID, created)));
  await assertFails(
    projectRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    projectRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
