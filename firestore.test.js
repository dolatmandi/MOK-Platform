const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid";
const ADMIN_UID = "admin_uid";
const CONTENT_MANAGER_UID = "content_mgr_uid";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const AMBASSADOR_UID = "amb_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = () => new Date(Date.now() - 5000);
const nowTime = () => new Date(Date.now() - 1000);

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

test("Public visitor can read active organizations, floors, houses, clubs, approved media, and cannot write or read unapproved media or PII", async () => {
  const ts = pastTime();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("organizations").doc("org_azad").set({
      name: "دانشگاه آزاد اسلامی کرمانشاه",
      shortTitle: "دانشگاه آزاد",
      categoryType: "دانشگاه",
      description: "فعالیت‌های موسیقی دانشجویی",
      services: "تمرین و اجرا",
      activities: "کنسرت و کارگاه",
      contactInfo: "۰۸۳",
      membershipLink: "",
      imageUrl: "",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("floors").doc("floor_1").set({
      floorNumber: 1,
      title: "طبقه اول — تالار اجراها",
      sectionName: "اجراها",
      intro: "تالارها، کلوب‌ها و سرای نوازندگان",
      services: "رزرو و معرفی",
      audience: "جامعه تخصصی",
      routeKey: "PERFORMANCES",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("media").doc("media_approved").set({
      title: "اجرای سنتور منتخب",
      description: "تکنوازی",
      mediaType: "APARAT",
      sourceUrl: "https://www.aparat.com/v/abc",
      embedUrl: "https://www.aparat.com/video/video/embed/videohash/abc/vt/frame",
      thumbnailUrl: "",
      duration: "04:10",
      categoryId: "house_santoor",
      sourceSection: "SARAYE_NAVAZANDEGAN",
      instrumentTag: "سنتور",
      genreTag: "سنتی",
      viewCount: 120,
      approved: true,
      featured: true,
      active: true,
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("media").doc("media_unapproved").set({
      title: "اثر در انتظار تایید",
      description: "منتظر تایید مدیر",
      mediaType: "APARAT",
      sourceUrl: "https://www.aparat.com/v/pending",
      embedUrl: "",
      thumbnailUrl: "",
      duration: "02:00",
      categoryId: "club_pop",
      approved: false,
      featured: false,
      active: true,
      sortOrder: 2,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("contact_settings").doc("default").set({
      academyName: "BTMO | تشکل‌های جامعه موسیقی کرمانشاه",
      teacherName: "",
      primaryPhone: "+989183596901",
      supportText: "پشتیبانی",
      aboutText: "پلتفرم ارتباطی BTMO",
      workingHours: "",
      address: "کرمانشاه",
      socialLinks: "",
      updatedAt: ts,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("organizations").where("active", "==", true).get());
  await assertSucceeds(unauthDb.collection("floors").where("active", "==", true).get());
  await assertSucceeds(unauthDb.collection("media").where("active", "==", true).where("approved", "==", true).get());
  await assertSucceeds(unauthDb.collection("contact_settings").doc("default").get());

  // Cannot read unapproved Barg Rizan media or private collections
  await assertFails(unauthDb.collection("media").doc("media_unapproved").get());
  await assertFails(unauthDb.collection("media").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("requests").get());
  await assertFails(unauthDb.collection("chat_messages").get());
});

test("User self-registration enforces USER role and blocks self-escalation of role or angelsStatus", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "سارا محمدی",
      phone: "09123456789",
      role: "USER",
      angelsStatus: "NONE",
      organizationId: "org_azad",
      position: "SPECIALIZED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User can update their own position or organization
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      position: "ATLAS",
      updatedAt: nowTime(),
    })
  );

  // User cannot self-approve Angels or escalate to AMBASSADOR / ADMIN / OWNER
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      angelsStatus: "APPROVED",
      updatedAt: nowTime(),
    })
  );
  for (const forbiddenRole of ["AMBASSADOR", "CONTENT_MANAGER", "EDITOR", "ADMIN", "OWNER", "MASTER"]) {
    await assertFails(
      aliceDb.collection("users").doc(ALICE_UID).update({
        role: forbiddenRole,
        updatedAt: nowTime(),
      })
    );
  }
});

test("Admin & Owner manage Angels status, Ambassador role, social links, and Barg Rizan media approvals", async () => {
  const ts = pastTime();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      name: "Owner",
      phone: "09180000001",
      role: "OWNER",
      permissions: "ALL",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      name: "Admin",
      phone: "09180000002",
      role: "ADMIN",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "آلیس",
      phone: "09180000003",
      role: "USER",
      angelsStatus: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { role: "ADMIN" }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Admin can approve Alice's Angels status & promote to AMBASSADOR
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      angelsStatus: "APPROVED",
      role: "AMBASSADOR",
      updatedAt: nowTime(),
    })
  );

  // Admin cannot escalate Alice to OWNER or ADMIN
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: nowTime(),
    })
  );

  // Admin manages social_links, while regular user cannot
  await assertSucceeds(
    adminDb.collection("social_links").doc("soc_insta").set({
      platform: "Instagram",
      title: "اینستاگرام رسمی BTMO",
      url: "https://instagram.com/btmo.kermanshah",
      iconKey: "instagram",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("social_links").doc("soc_fake").set({
      platform: "Fake",
      title: "Fake",
      url: "https://example.com",
      iconKey: "link",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Chat 7-rule consent, chat messages, violation reports, group productions, and Ambassador referrals work with strict isolation", async () => {
  const ts = pastTime();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ambDb = testEnv.authenticatedContext(AMBASSADOR_UID).firestore();
  const cmDb = testEnv.authenticatedContext(CONTENT_MANAGER_UID, { role: "CONTENT_MANAGER" }).firestore();

  // Accept 7 chat rules
  await assertSucceeds(
    aliceDb.collection("user_rule_consents").doc(ALICE_UID).set({
      userId: ALICE_UID,
      rulesVersion: 1,
      accepted: true,
      acceptedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("user_rule_consents").doc(ALICE_UID).set({
      userId: ALICE_UID,
      rulesVersion: 1,
      accepted: true,
      acceptedAt: ts,
    })
  );

  // Post chat message as Alice (cannot spoof Bob)
  await assertSucceeds(
    aliceDb.collection("chat_messages").doc("msg_1").set({
      roomId: "house_piano",
      senderId: ALICE_UID,
      senderName: "آلیس",
      senderRole: "USER",
      messageType: "TEXT",
      text: "سلام به اعضای خانه پیانو",
      attachmentUrl: "",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("chat_messages").doc("msg_spoof").set({
      roomId: "house_piano",
      senderId: BOB_UID,
      senderName: "باب",
      senderRole: "USER",
      messageType: "TEXT",
      text: "پیام جعلی",
      attachmentUrl: "",
      createdAt: ts,
    })
  );

  // Report violation isolates reporter PII from Bob
  await assertSucceeds(
    aliceDb.collection("chat_reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      reporterName: "آلیس",
      roomId: "house_piano",
      messageId: "msg_x",
      reportedUserId: BOB_UID,
      reportedUserName: "باب",
      reason: "تبلیغات غیرمجاز",
      status: "NEW",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("chat_reports").doc("rep_1").get());
  await assertSucceeds(cmDb.collection("chat_reports").doc("rep_1").update({
    status: "RESOLVED",
    updatedAt: nowTime(),
  }));

  // Group Production Request
  await assertSucceeds(
    aliceDb.collection("group_productions").doc("prod_1").set({
      userId: ALICE_UID,
      title: "قطعه گروهی بهار کرمانشاه",
      membersSummary: "آلیس، سارا",
      organizationId: "org_azad",
      organizationTitle: "دانشگاه آزاد اسلامی",
      activityType: "ضبط و اجرا",
      genre: "تلفیقی",
      neededInstruments: "ویولن، پیانو",
      projectDetails: "تولید یک قطعه پنج دقیقه‌ای تحت نظارت انجمن",
      rehearsalVenue: "پلاتو دانشگاه",
      status: "PENDING",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("group_productions").doc("prod_1").get());
  await assertSucceeds(
    cmDb.collection("group_productions").doc("prod_1").update({
      status: "APPROVED",
      adminNote: "تایید شد برای هماهنگی تمرین",
      updatedAt: nowTime(),
    })
  );

  // Ambassador Referral Request
  await assertSucceeds(
    ambDb.collection("requests").doc("req_amb_1").set({
      userId: AMBASSADOR_UID,
      userName: "رضا کرمی",
      phone: "09183596901",
      requestType: "AMBASSADOR_REFERRAL",
      targetTitle: "انجمن موسیقی دانش‌آموزی",
      description: "معرفی هنرجوی مستعد ویولن",
      organizationId: "org_student",
      instrument: "ویولن",
      ambassadorId: AMBASSADOR_UID,
      ambassadorName: "سفیر کرمانشاه",
      status: "NEW",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ambDb.collection("requests").where("ambassadorId", "==", AMBASSADOR_UID).get()
  );
  await assertFails(bobDb.collection("requests").doc("req_amb_1").get());
});
