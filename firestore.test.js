const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "nestorguzmandesarrollo@gmail.com";
const MEMBER_UID = "member_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Usuario no autenticado no puede leer ni escribir iglesia/comunicado_principal", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("iglesia").doc("comunicado_principal").get());
  await assertFails(unauthDb.collection("iglesia").get());
  await assertFails(
    unauthDb.collection("iglesia").doc("comunicado_principal").set({
      titulo: "Aviso falso",
      contenido: "Contenido no autorizado",
      autorNombre: "Anonimo",
      authorId: MEMBER_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Miembro autenticado puede leer comunicado_principal pero no puede escribir ni listar colección", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("iglesia").doc("comunicado_principal").set({
      titulo: "Bienvenidos",
      contenido: "Nos reunimos este domingo a las 10:00 a. m.",
      autorNombre: "Pastor",
      authorId: ADMIN_UID,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(memberDb.collection("iglesia").doc("comunicado_principal").get());
  await assertFails(memberDb.collection("iglesia").get());
  await assertFails(
    memberDb.collection("iglesia").doc("comunicado_principal").update({
      titulo: "Cambio no autorizado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    memberDb.collection("admins").doc(MEMBER_UID).set({
      uid: MEMBER_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Correo admin sin verificación (email_verified: false) es rechazado", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertFails(
    spoofDb.collection("iglesia").doc("comunicado_principal").set({
      titulo: "Spoof",
      contenido: "Intento con correo no verificado",
      autorNombre: "Spoof",
      authorId: "spoof_uid",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin autenticado puede crear y actualizar comunicado_principal respetando el esquema", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    adminDb.collection("iglesia").doc("comunicado_principal").set({
      titulo: "Palabra de esta semana",
      contenido: "Primer párrafo del aviso.\n\nSegundo párrafo de invitación.",
      autorNombre: "Mila Toluca",
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      titulo: "Palabra actualizada",
      contenido: "Nuevo cuerpo actualizado para toda la iglesia.",
      autorNombre: "Mila Toluca",
      authorId: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Rechazar mutación de createdAt
  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rechazar campo fantasma (ghost field) o @DocumentId "id"
  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      id: "comunicado_principal",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rechazar timestamp en el futuro
  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      titulo: "Futuro",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Discipulado Semanal: miembro autenticado lee, no autenticado y no-admin son rechazados, admin crea y actualiza", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertFails(unauthDb.collection("iglesia").doc("discipulado_semanal").get());
  await assertFails(
    memberDb.collection("iglesia").doc("discipulado_semanal").set({
      titulo: "Tema no autorizado",
      contenido: "Contenido de prueba",
      autorNombre: "Miembro",
      authorId: MEMBER_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    adminDb.collection("iglesia").doc("discipulado_semanal").set({
      titulo: "Discipulado: Caminando en la Fe",
      contenido: "1. Base bíblica: Hebreos 11:1\n2. Puntos de reflexión...",
      autorNombre: "Mila Toluca • Discipulado",
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(memberDb.collection("iglesia").doc("discipulado_semanal").get());

  await assertSucceeds(
    adminDb.collection("iglesia").doc("discipulado_semanal").update({
      titulo: "Discipulado: Amor en Acción",
      contenido: "Tema actualizado de la semana.",
      autorNombre: "Mila Toluca • Discipulado",
      authorId: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    memberDb.collection("iglesia").doc("discipulado_semanal").update({
      contenido: "Intento de edición",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
