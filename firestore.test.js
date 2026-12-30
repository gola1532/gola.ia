const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any user document or subcollection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Sneaky",
      module: "chat",
      modelId: "gemini-4-hydrogen",
      lastPreview: "",
      messageCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      assistantName: "GOLA.IA",
      personality: "Estratégica, natural e objetiva",
      tone: "Educada e confiante",
      detailLevel: "equilibrado",
      language: "pt-BR",
      modelId: "gemini-4-hydrogen",
      voiceName: "",
      memoryEnabled: true,
      autoSpeak: false,
      activityLogEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      detailLevel: "aprofundado",
      autoSpeak: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      assistantName: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tone: "Futuro",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Conversations & immutable messages subcollection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Plano de negócio",
      module: "chat",
      modelId: "gemini-4-hydrogen",
      lastPreview: "Olá GOLA",
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty/filtered list works for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_bad").set({
      id: "conv_bad",
      userId: ALICE_UID,
      title: "Bad",
      module: "chat",
      modelId: "gemini-4-hydrogen",
      lastPreview: "",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Messages create & immutability
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "assistant",
      content: "Resposta verificada.",
      modelUsed: "gemini-4-hydrogen",
      confidence: "alta",
      sources: ["https://firebase.google.com"],
      hasAttachment: false,
      createdAt: pastDate(2000),
    })
  );
  await assertFails(msgRef.update({ content: "Alterada" }));
  await assertSucceeds(msgRef.delete());
});

test("Memories CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(8000);
  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      category: "meta",
      title: "Lançar aplicativo SaaS",
      content: "Objetivo de lançar o MVP em 90 dias.",
      source: "usuário",
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    memRef.update({
      enabled: false,
      content: "Objetivo atualizado para 60 dias.",
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_bad").set({
      userId: ALICE_UID,
      category: "invalida",
      title: "Teste",
      content: "Teste",
      source: "usuário",
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(memRef.delete());
});

test("Orchestration lifecycle and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(10000);
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("orchestrations").doc("orch_1");

  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      goal: "Criar uma empresa de tecnologia",
      status: "planning",
      summary: "",
      qualityScore: 0,
      confidence: "pendente",
      verificationNotes: "",
      improvements: [],
      steps: [],
      modelUsed: "gemini-4-hydrogen",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Running -> Completed allowed
  await assertSucceeds(
    taskRef.update({
      status: "completed",
      summary: "Projeto estruturado com sucesso.",
      qualityScore: 92,
      confidence: "alta",
      verificationNotes: "Todas as etapas revisadas.",
      improvements: ["Validar precificação com 10 clientes piloto."],
      steps: [
        {
          stepId: "s1",
          title: "Planejamento",
          description: "Definir proposta de valor",
          tool: "gemini-4-hydrogen",
          status: "completed",
          output: "Proposta definida.",
        },
      ],
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: updating a completed task must fail
  await assertFails(
    taskRef.update({
      status: "running",
      updatedAt: pastDate(500),
    })
  );
});

test("Activity log append-only rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("activity").doc("log_1");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      action: "Memória criada",
      module: "memoria",
      detail: "Preferência salva com autorização do usuário.",
      createdAt: pastDate(1000),
    })
  );

  await assertFails(logRef.update({ action: "Tampered" }));
  await assertSucceeds(logRef.delete());
});
