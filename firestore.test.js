const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alamin";
const BUYER_UID = "buyer_rakib";
const OTHER_UID = "other_user";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users cannot read or write folders, files, chunks, or payments", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("folders").where("published", "==", true).get());
  await assertFails(
    unauth.collection("folders").doc("f1").set({
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      name: "Physics",
      description: "",
      defaultPriceBdt: 50,
      accentKey: "TEAL",
      fileCount: 0,
      published: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(unauth.collection("paymentRequests").where("buyerUid", "==", BUYER_UID).get());
});

test("Owner can create, update, query, and upload PDF/DOC/JPG files + chunks into separate folders", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    ownerDb.collection("folders").doc("folder_physics").set({
      ownerUid: OWNER_UID,
      ownerName: "Alamin Islam",
      name: "HSC Physics Notes",
      description: "Chapter 1-5 PDF and JPG notes",
      defaultPriceBdt: 50,
      accentKey: "TEAL",
      fileCount: 0,
      published: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered queries matching client repository succeed
  await assertSucceeds(
    ownerDb.collection("folders").where("ownerUid", "==", OWNER_UID).get()
  );
  await assertSucceeds(
    ownerDb.collection("folders").where("published", "==", true).get()
  );
  // Unfiltered list query fails
  await assertFails(ownerDb.collection("folders").get());

  // Partial update on folder succeeds, immutable field update fails
  await assertSucceeds(
    ownerDb.collection("folders").doc("folder_physics").update({
      fileCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    ownerDb.collection("folders").doc("folder_physics").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Create NoteFile (NO @DocumentId `id` field)
  await assertSucceeds(
    ownerDb.collection("noteFiles").doc("file_pdf_1").set({
      folderId: "folder_physics",
      ownerUid: OWNER_UID,
      ownerName: "Alamin Islam",
      fileName: "electrostatics_lecture.pdf",
      fileType: "PDF",
      mimeType: "application/pdf",
      sizeBytes: 120000,
      chunkCount: 1,
      priceBdt: 50,
      published: true,
      downloadCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost `id` field matching @DocumentId constraint
  await assertFails(
    ownerDb.collection("noteFiles").doc("file_pdf_ghost").set({
      id: "file_pdf_ghost",
      folderId: "folder_physics",
      ownerUid: OWNER_UID,
      ownerName: "Alamin Islam",
      fileName: "ghost.pdf",
      fileType: "PDF",
      mimeType: "application/pdf",
      sizeBytes: 1000,
      chunkCount: 1,
      priceBdt: 50,
      published: true,
      downloadCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Upload chunk 0
  await assertSucceeds(
    ownerDb
      .collection("noteFiles")
      .doc("file_pdf_1")
      .collection("chunks")
      .doc("0")
      .set({
        fileId: "file_pdf_1",
        ownerUid: OWNER_UID,
        chunkIndex: 0,
        dataBase64: "JVBERi0xLjQK",
        createdAt: created,
      })
  );

  // Owner can download their own file chunk immediately
  await assertSucceeds(
    ownerDb.collection("noteFiles").doc("file_pdf_1").collection("chunks").doc("0").get()
  );
});

test("Paywall enforces bKash (01521313933) / Nagad (01730471248) payment before chunk download", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("folders").doc("folder_1").set({
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      name: "BCS Math",
      description: "Paid notes",
      defaultPriceBdt: 100,
      accentKey: "AMBER",
      fileCount: 1,
      published: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("noteFiles").doc("file_paid").set({
      folderId: "folder_1",
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      fileName: "algebra_master.pdf",
      fileType: "PDF",
      mimeType: "application/pdf",
      sizeBytes: 2048,
      chunkCount: 1,
      priceBdt: 100,
      published: true,
      downloadCount: 0,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("noteFiles").doc("file_paid").collection("chunks").doc("0").set({
      fileId: "file_paid",
      ownerUid: OWNER_UID,
      chunkIndex: 0,
      dataBase64: "JVBERi0xLjQK",
      createdAt: created,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // 1. Buyer can see published metadata, CANNOT download chunk before payment unlock
  await assertSucceeds(
    buyerDb
      .collection("noteFiles")
      .where("folderId", "==", "folder_1")
      .where("published", "==", true)
      .get()
  );
  await assertFails(
    buyerDb.collection("noteFiles").doc("file_paid").collection("chunks").doc("0").get()
  );

  // 2. Wrong receiver number or wrong amount or self-approval is rejected
  await assertFails(
    buyerDb.collection("paymentRequests").doc("pay_wrong_num").set({
      buyerUid: BUYER_UID,
      buyerName: "Rakib",
      ownerUid: OWNER_UID,
      folderId: "folder_1",
      fileId: "file_paid",
      fileName: "algebra_master.pdf",
      method: "BKASH",
      receiverNumber: "01999999999",
      senderNumber: "01812345678",
      transactionId: "TRX12345",
      amountBdt: 100,
      status: "PENDING",
      note: "",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    buyerDb.collection("paymentRequests").doc("pay_self_approve").set({
      buyerUid: BUYER_UID,
      buyerName: "Rakib",
      ownerUid: OWNER_UID,
      folderId: "folder_1",
      fileId: "file_paid",
      fileName: "algebra_master.pdf",
      method: "BKASH",
      receiverNumber: "01521313933",
      senderNumber: "01812345678",
      transactionId: "TRX12345",
      amountBdt: 100,
      status: "APPROVED",
      note: "",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  // Buyer cannot forge unlock doc
  await assertFails(
    buyerDb.collection("unlocks").doc(`${BUYER_UID}_file_paid`).set({
      buyerUid: BUYER_UID,
      ownerUid: OWNER_UID,
      fileId: "file_paid",
      folderId: "folder_1",
      paymentRequestId: "pay_1",
      amountBdt: 100,
      method: "BKASH",
      createdAt: pastDate(2000),
    })
  );

  // 3. Valid bKash payment request to 01521313933 succeeds
  await assertSucceeds(
    buyerDb.collection("paymentRequests").doc("pay_bkash_1").set({
      buyerUid: BUYER_UID,
      buyerName: "Rakib Hasan",
      ownerUid: OWNER_UID,
      folderId: "folder_1",
      fileId: "file_paid",
      fileName: "algebra_master.pdf",
      method: "BKASH",
      receiverNumber: "01521313933",
      senderNumber: "01812345678",
      transactionId: "BGH7X92K1M",
      amountBdt: 100,
      status: "PENDING",
      note: "Sent via bKash app",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Buyer cannot approve their own payment request
  await assertFails(
    buyerDb.collection("paymentRequests").doc("pay_bkash_1").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot approve without atomically creating unlock doc
  await assertFails(
    ownerDb.collection("paymentRequests").doc("pay_bkash_1").update({
      status: "APPROVED",
      note: "Verified",
      updatedAt: pastDate(1000),
    })
  );

  // 4. Owner approves in atomic WriteBatch creating unlock doc
  const batch = ownerDb.batch();
  batch.update(ownerDb.collection("paymentRequests").doc("pay_bkash_1"), {
    status: "APPROVED",
    note: "bKash TrxID verified",
    updatedAt: pastDate(1000),
  });
  batch.set(ownerDb.collection("unlocks").doc(`${BUYER_UID}_file_paid`), {
    buyerUid: BUYER_UID,
    ownerUid: OWNER_UID,
    fileId: "file_paid",
    folderId: "folder_1",
    paymentRequestId: "pay_bkash_1",
    amountBdt: 100,
    method: "BKASH",
    createdAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Terminal state lock: cannot revert approved payment back to PENDING or REJECTED
  await assertFails(
    ownerDb.collection("paymentRequests").doc("pay_bkash_1").update({
      status: "REJECTED",
      updatedAt: pastDate(500),
    })
  );

  // 5. Now Buyer CAN download chunk and increment downloadCount; non-paying Other user still CANNOT
  await assertSucceeds(
    buyerDb.collection("noteFiles").doc("file_paid").collection("chunks").doc("0").get()
  );
  await assertSucceeds(
    buyerDb.collection("noteFiles").doc("file_paid").update({
      downloadCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    otherDb.collection("noteFiles").doc("file_paid").collection("chunks").doc("0").get()
  );
});

test("Nagad payment (01730471248) and free file download validation", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("folders").doc("folder_2").set({
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      name: "English",
      description: "Notes",
      defaultPriceBdt: 0,
      accentKey: "INDIGO",
      fileCount: 2,
      published: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("noteFiles").doc("file_free").set({
      folderId: "folder_2",
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      fileName: "vocab_sample.jpg",
      fileType: "JPG",
      mimeType: "image/jpeg",
      sizeBytes: 512,
      chunkCount: 1,
      priceBdt: 0,
      published: true,
      downloadCount: 0,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("noteFiles").doc("file_free").collection("chunks").doc("0").set({
      fileId: "file_free",
      ownerUid: OWNER_UID,
      chunkIndex: 0,
      dataBase64: "/9j/4AAQ",
      createdAt: created,
    });
    await db.collection("noteFiles").doc("file_doc").set({
      folderId: "folder_2",
      ownerUid: OWNER_UID,
      ownerName: "Alamin",
      fileName: "essay_guide.docx",
      fileType: "DOC",
      mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      sizeBytes: 4096,
      chunkCount: 1,
      priceBdt: 75,
      published: true,
      downloadCount: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  // Free published file is directly downloadable
  await assertSucceeds(
    buyerDb.collection("noteFiles").doc("file_free").collection("chunks").doc("0").get()
  );
  // Valid Nagad payment to 01730471248 succeeds
  await assertSucceeds(
    buyerDb.collection("paymentRequests").doc("pay_nagad_1").set({
      buyerUid: BUYER_UID,
      buyerName: "Rakib",
      ownerUid: OWNER_UID,
      folderId: "folder_2",
      fileId: "file_doc",
      fileName: "essay_guide.docx",
      method: "NAGAD",
      receiverNumber: "01730471248",
      senderNumber: "01711223344",
      transactionId: "NGD987654",
      amountBdt: 75,
      status: "PENDING",
      note: "",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});
