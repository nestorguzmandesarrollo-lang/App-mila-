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
const SECOND_ADMIN_UID = "admin_uid_002";
const SECOND_ADMIN_EMAIL = "pastor.invitado@example.com";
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

  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      id: "comunicado_principal",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    adminDb.collection("iglesia").doc("comunicado_principal").update({
      titulo: "Futuro",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Prédicas: no autenticados son rechazados; miembros listan con filtro es_en_vivo pero no escriben", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("predicas").doc("sermon_1").set({
      titulo: "Fe que mueve montañas",
      predicador: "Pastor Néstor",
      serie: "Vida en el Espíritu",
      fecha: new Date(Date.now() - 10000),
      plataforma: "youtube",
      url_original: "https://youtu.be/dQw4w9WgXcQ",
      url_embed: "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0&rel=0",
      es_en_vivo: false,
      notas: "Marcos 11:22-24",
      authorId: ADMIN_UID,
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("predicas").where("es_en_vivo", "in", [true, false]).get());

  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(
    memberDb.collection("predicas").where("es_en_vivo", "in", [true, false]).orderBy("fecha", "desc").get()
  );
  await assertFails(memberDb.collection("predicas").get());
  await assertFails(
    memberDb.collection("predicas").doc("sermon_1").update({
      es_en_vivo: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Prédicas: admin puede crear, alternar es_en_vivo, editar notas y eliminar", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    adminDb.collection("predicas").doc("sermon_live_1").set({
      titulo: "Culto Dominical en Vivo",
      predicador: "Pastor Principal",
      serie: "Casa de Paz",
      fecha: created,
      plataforma: "youtube",
      url_original: "https://www.youtube.com/watch?v=abc123XYZ00",
      url_embed: "https://www.youtube.com/embed/abc123XYZ00?autoplay=0&rel=0",
      es_en_vivo: true,
      notas: "Salmos 23:1-6",
      authorId: ADMIN_UID,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("predicas").doc("sermon_live_1").update({
      es_en_vivo: false,
      notas: "Salmos 23 completo y guía de estudio.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    adminDb.collection("predicas").doc("sermon_live_1").update({
      fecha: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(adminDb.collection("predicas").doc("sermon_live_1").delete());
});

test("Peticiones de oración: miembro crea y lista solo las propias; admin lista todas", async () => {
  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(
    memberDb.collection("peticiones_oracion").doc("pet_1").set({
      userId: MEMBER_UID,
      nombre: "María López",
      mensaje: "Pido oración por la salud de mi familia.",
      sermonTitulo: "Culto Dominical",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    memberDb.collection("peticiones_oracion").where("userId", "==", MEMBER_UID).get()
  );
  await assertFails(memberDb.collection("peticiones_oracion").get());

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(adminDb.collection("peticiones_oracion").get());
});

test("ConfiguracionAdmin: correo autorizado en configuracion/admin puede administrar prédicas y leer peticiones", async () => {
  const rootAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    rootAdminDb.collection("configuracion").doc("admin").set({
      pinMaestro: "202600",
      correosAutorizados: [ADMIN_EMAIL, SECOND_ADMIN_EMAIL],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();
  await assertFails(
    memberDb.collection("configuracion").doc("admin").set({
      pinMaestro: "999999",
      correosAutorizados: ["miembro@example.com"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const secondAdminDb = testEnv
    .authenticatedContext(SECOND_ADMIN_UID, { email: SECOND_ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(
    secondAdminDb.collection("predicas").doc("predica_pastor_2").set({
      titulo: "Mensaje Pastoral",
      predicador: "Pastor Invitado",
      serie: "Familia",
      fecha: new Date(Date.now() - 1000),
      plataforma: "youtube",
      url_original: "https://youtu.be/dQw4w9WgXcQ",
      url_embed: "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0&rel=0",
      es_en_vivo: false,
      notas: "Efesios 5",
      authorId: SECOND_ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(secondAdminDb.collection("peticiones_oracion").get());
});

test("Eventos: miembros autenticados pueden listar con filtro fecha_millis > 0 pero no escribir; admin crea, edita y elimina", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const created = new Date(Date.now() - 5000);
  const futureEventMillis = Date.now() + 86400000;

  // Admin crea evento válido con collection("eventos").add(...) e imagen Base64 ligera (< 100 KB)
  const createdEventRef = await assertSucceeds(
    adminDb.collection("eventos").add({
      titulo: "Noche de Adoración y Oración",
      descripcion: "Un tiempo especial de alabanza para toda la familia.",
      fecha_millis: futureEventMillis,
      hora_texto: "7:00 p. m.",
      lugar: "Calle Independencia No. 76",
      imagen_base64: "/9j/4AAQSkZJRgABAQAAAQABAAD/",
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  const createdEventId = createdEventRef.id;

  // No autenticado es rechazado
  await assertFails(unauthDb.collection("eventos").where("fecha_millis", ">", 0).get());

  // Miembro autenticado puede consultar con where("fecha_millis", ">", 0).orderBy("fecha_millis", "asc") y leer documento, pero no sin filtro ni escribir
  await assertSucceeds(
    memberDb.collection("eventos").where("fecha_millis", ">", 0).orderBy("fecha_millis", "asc").get()
  );
  await assertSucceeds(memberDb.collection("eventos").doc(createdEventId).get());
  await assertFails(memberDb.collection("eventos").get());
  await assertFails(
    memberDb.collection("eventos").add({
      titulo: "Evento no autorizado",
      descripcion: "Intento de miembro",
      fecha_millis: futureEventMillis,
      hora_texto: "10:00 a. m.",
      lugar: "Iglesia",
      imagen_base64: "",
      authorId: MEMBER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(memberDb.collection("eventos").doc(createdEventId).delete());

  // Admin puede actualizar y eliminar, pero no alterar createdAt
  await assertSucceeds(
    adminDb.collection("eventos").doc(createdEventId).update({
      lugar: "Auditorio Principal Mila Toluca",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("eventos").doc(createdEventId).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("eventos").doc(createdEventId).delete());
});

test("Consejería pastoral: aislamiento 1 a 1, congregante crea/envía mensajes, otro usuario es bloqueado y admin responde/archiva", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();
  const otherMemberDb = testEnv
    .authenticatedContext("other_member_uid_003", { email: "otro@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const chatId = "chat_dev_abc123";
  const nowPast = new Date(Date.now() - 2000);

  // No autenticado no puede leer ni escribir chats ni mensajes
  await assertFails(unauthDb.collection("chats_pastorales").doc(chatId).get());
  await assertFails(unauthDb.collection("chats_pastorales").get());

  // Congregante puede escuchar su propio chat aún inexistente (get == null)
  await assertSucceeds(memberDb.collection("chats_pastorales").doc(chatId).get());

  // Congregante crea conversación y envía primer mensaje
  await assertSucceeds(
    memberDb.collection("chats_pastorales").doc(chatId).set({
      chat_id: chatId,
      ownerUid: MEMBER_UID,
      nombre_congregante: "Ana Torres",
      ultimo_mensaje: "Hola pastor, necesito consejo sobre mi familia.",
      fecha_actualizacion: nowPast,
      no_leido_admin: true,
      no_leido_congregante: false,
      archivado: false,
      createdAt: nowPast,
    })
  );

  await assertSucceeds(
    memberDb.collection("chats_pastorales").doc(chatId).collection("mensajes").doc("msg_1").set({
      ownerUid: MEMBER_UID,
      texto: "Hola pastor, necesito consejo sobre mi familia.",
      emisor: "congregante",
      nombre_emisor: "Ana Torres",
      timestamp: nowPast,
    })
  );

  // Congregante no puede hacerse pasar por pastor
  await assertFails(
    memberDb.collection("chats_pastorales").doc(chatId).collection("mensajes").doc("msg_fake_pastor").set({
      ownerUid: MEMBER_UID,
      texto: "Falso mensaje pastoral",
      emisor: "pastor",
      nombre_emisor: "Equipo Pastoral Mila",
      timestamp: new Date(Date.now() - 1000),
    })
  );

  // Congregante puede listar sus propios mensajes filtrando por ownerUid
  await assertSucceeds(
    memberDb
      .collection("chats_pastorales")
      .doc(chatId)
      .collection("mensajes")
      .where("ownerUid", "==", MEMBER_UID)
      .get()
  );

  // Otro congregante NO puede leer el chat, ni listar chats, ni leer/escribir mensajes ajenos
  await assertFails(otherMemberDb.collection("chats_pastorales").doc(chatId).get());
  await assertFails(otherMemberDb.collection("chats_pastorales").get());
  await assertFails(
    otherMemberDb
      .collection("chats_pastorales")
      .doc(chatId)
      .collection("mensajes")
      .where("ownerUid", "==", MEMBER_UID)
      .get()
  );
  await assertFails(
    otherMemberDb.collection("chats_pastorales").doc(chatId).collection("mensajes").doc("msg_hijack").set({
      ownerUid: MEMBER_UID,
      texto: "Intento intruso",
      emisor: "congregante",
      nombre_emisor: "Intruso",
      timestamp: new Date(Date.now() - 1000),
    })
  );

  // Admin lista bandeja de consejería, lee mensajes, responde como pastor y archiva conversación
  await assertSucceeds(adminDb.collection("chats_pastorales").orderBy("fecha_actualizacion", "desc").get());
  await assertSucceeds(
    adminDb.collection("chats_pastorales").doc(chatId).collection("mensajes").orderBy("timestamp", "asc").get()
  );

  await assertSucceeds(
    adminDb.collection("chats_pastorales").doc(chatId).collection("mensajes").doc("msg_2").set({
      ownerUid: MEMBER_UID,
      texto: "Hola Ana, con gusto oramos contigo y platicamos hoy.",
      emisor: "pastor",
      nombre_emisor: "Equipo Pastoral Mila",
      timestamp: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    adminDb.collection("chats_pastorales").doc(chatId).update({
      ultimo_mensaje: "Hola Ana, con gusto oramos contigo y platicamos hoy.",
      fecha_actualizacion: new Date(Date.now() - 1000),
      no_leido_admin: false,
      no_leido_congregante: true,
    })
  );

  await assertSucceeds(
    adminDb.collection("chats_pastorales").doc(chatId).update({
      archivado: true,
      no_leido_admin: false,
      fecha_actualizacion: new Date(Date.now() - 500),
    })
  );

  // Mensajes son inmutables (update prohibido incluso para admin)
  await assertFails(
    adminDb.collection("chats_pastorales").doc(chatId).collection("mensajes").doc("msg_2").update({
      texto: "Texto alterado",
    })
  );
});

test("Discipulados: miembros autenticados listan por fecha_millis > 0 desc; solo admin puede crear, editar y eliminar", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const memberDb = testEnv
    .authenticatedContext(MEMBER_UID, { email: "miembro@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = new Date(Date.now() - 5000);
  const fechaMillis = Date.now() - 2000;

  // Admin crea estudio de discipulado válido con collection("discipulados").add(...)
  const createdDiscRef = await assertSucceeds(
    adminDb.collection("discipulados").add({
      titulo: "Identidad en Cristo",
      pasaje: "Efesios 1:3-14",
      contenido: "Primer párrafo del estudio.\n\nSegundo párrafo de aplicación práctica.",
      preguntas: "1. ¿Qué significa ser adoptado por Dios?\n2. ¿Cómo vives esta verdad hoy?",
      fecha_millis: fechaMillis,
      fecha: "10 de diciembre de 2026",
      resumen: "Aprendimos quiénes somos como hijos de Dios según Efesios 1.",
      palabra: "Primer párrafo del estudio.\n\nSegundo párrafo de aplicación práctica.",
      versiculos: [
        { cita: "Efesios 1:3-5", texto: "Nos predestinó para ser adoptados hijos suyos." },
        { cita: "2 Corintios 5:17", texto: "" },
      ],
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  const createdDiscId = createdDiscRef.id;

  // No autenticado es rechazado
  await assertFails(
    unauthDb
      .collection("discipulados")
      .where("fecha_millis", ">", 0)
      .orderBy("fecha_millis", "desc")
      .get()
  );
  await assertFails(unauthDb.collection("discipulados").doc(createdDiscId).get());

  // Miembro autenticado puede listar con where("fecha_millis", ">", 0).orderBy("fecha_millis", "desc") y leer detalle
  await assertSucceeds(
    memberDb
      .collection("discipulados")
      .where("fecha_millis", ">", 0)
      .orderBy("fecha_millis", "desc")
      .get()
  );
  await assertSucceeds(memberDb.collection("discipulados").doc(createdDiscId).get());
  // Consulta sin filtro fecha_millis > 0 es rechazada
  await assertFails(memberDb.collection("discipulados").get());

  // Miembro NO puede escribir, editar ni eliminar
  await assertFails(
    memberDb.collection("discipulados").add({
      titulo: "No autorizado",
      pasaje: "Juan 3:16",
      contenido: "Texto",
      preguntas: "",
      fecha_millis: fechaMillis,
      fecha: "10 de diciembre de 2026",
      resumen: "Intento de miembro",
      palabra: "Texto",
      versiculos: [],
      authorId: MEMBER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    memberDb.collection("discipulados").doc(createdDiscId).update({
      titulo: "Editado por miembro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(memberDb.collection("discipulados").doc(createdDiscId).delete());

  // Admin puede editar campos permitidos preservando createdAt y authorId
  await assertSucceeds(
    adminDb.collection("discipulados").doc(createdDiscId).update({
      titulo: "Nuestra Identidad en Cristo",
      pasaje: "Efesios 1:3-14 · 2 Corintios 5:17",
      contenido: "Enseñanza actualizada para toda la iglesia.",
      palabra: "Enseñanza actualizada para toda la iglesia.",
      preguntas: "1. ¿Qué promesa te habló más esta semana?",
      resumen: "Resumen actualizado del estudio bíblico.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin NO puede alterar createdAt, agregar campo fantasma ni usar timestamp futuro
  await assertFails(
    adminDb.collection("discipulados").doc(createdDiscId).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("discipulados").doc(createdDiscId).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("discipulados").doc(createdDiscId).update({
      titulo: "Futuro",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Admin puede eliminar
  await assertSucceeds(adminDb.collection("discipulados").doc(createdDiscId).delete());
});
