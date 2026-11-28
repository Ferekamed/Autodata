const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_tech_01";
const BOB_UID = "bob_tech_02";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function buildVehiclePayload(uid, vin, now) {
  return {
    userId: uid,
    vin,
    make: "Volkswagen",
    model: "Golf VII",
    year: 2018,
    trim: "1.6 TDI Comfortline",
    engineCode: "DDYA",
    horsepower: "115 HP",
    fuelType: "Diesel",
    transmission: "7-Speed DSG (DQ200)",
    driveType: "FWD",
    exteriorImageUrl: "",
    interiorImageUrl: "",
    sourceNote: "Gemini + Grounding",
    tireSpecs: {
      frontTire: "205/55 R16 91V",
      rearTire: "205/55 R16 91V",
      rimSize: "6.5J x 16 ET46",
      boltPattern: "5x112",
      centerBore: "57.1 mm",
      pressureUnloadedFront: "33 PSI / 2.3 Bar",
      pressureUnloadedRear: "32 PSI / 2.2 Bar",
      pressureLoadedFront: "36 PSI / 2.5 Bar",
      pressureLoadedRear: "41 PSI / 2.8 Bar",
    },
    fluidSpecs: {
      oilViscosity: "0W-30 / 5W-30",
      oilApproval: "VW 504 00 / 507 00",
      oilCapacityWithFilter: "4.7 L",
      oilCapacityWithoutFilter: "4.3 L",
      coolantType: "G12evo / G13 (Pembe / Pink)",
      coolantCapacity: "8.2 L",
      transmissionFluid: "G 052 512 A2 (1.7 L)",
      brakeFluid: "DOT 4 LV (VW 501 14)",
      adBlueCapacity: "12.0 L",
    },
    maintenanceList: [
      {
        intervalKm: 15000,
        isHeavy: false,
        titleTr: "Periyodik Bakım",
        titleEn: "Periodic Maintenance",
        laborHours: "1.2 saat / hrs",
        parts: ["03N115562B", "5Q0129620B"],
      },
    ],
    skeletonParts: [
      {
        partKey: "front_left_fender",
        oemCode: "5G0821105A",
        nameTr: "Sol Ön Çamurluk",
        nameEn: "Front Left Fender",
        notesTr: "Sac panel",
        notesEn: "Steel panel",
      },
    ],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write profiles, vehicles, or oem parts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "a@b.com",
      displayName: "Alice",
      subscription_status: "trial",
      license_expiry_date: new Date(Date.now() + 86400000),
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vehicles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("oem_parts").get());
});

test("Authenticated owner can create & update user profile and license status, but rejects ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const futureExpiry = new Date(Date.now() + 14 * 86400000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@autodata.tr",
      displayName: "Alice Usta",
      subscription_status: "trial",
      license_expiry_date: futureExpiry,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscription_status: "active_pro",
      license_expiry_date: new Date(Date.now() + 30 * 86400000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid subscription_status enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscription_status: "free_forever",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@autodata.tr",
      displayName: "Bob",
      subscription_status: "trial",
      license_expiry_date: futureExpiry,
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner can write, list, and update vehicles and OEM parts; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const vin = "WVWZZZAUZJW123456";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc(vin).set(
      buildVehiclePayload(ALICE_UID, vin, now)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("oem_parts").doc("5G0821105A").set({
      userId: ALICE_UID,
      oemCode: "5G0821105A",
      partNameTr: "Sol Ön Çamurluk",
      partNameEn: "Front Left Fender",
      category: "Exterior Body",
      descriptionTr: "Ön sol kaporta çamurluk sacı",
      descriptionEn: "Front left quarter fender panel",
      crossReferences: ["VAN WEZEL 5896655"],
      compatibleVehicles: [{ make: "Volkswagen", model: "Golf VII", years: "2013-2020", engine: "1.6 TDI / 1.4 TSI" }],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vehicles").doc(vin).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vehicles").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("oem_parts").doc("5G0821105A").get());
});

test("Pre-ISO classic short chassis (6-16 chars, 1980+) succeeds and invalid <6 char VIN fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const classicChassis = "131A4-0245819";
  const classicPayload = {
    ...buildVehiclePayload(ALICE_UID, classicChassis, now),
    make: "Tofaş / Fiat",
    model: "Şahin 1.6",
    year: 1988,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc(classicChassis).set(classicPayload)
  );

  // Reject too-short chassis (< 6 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("131A4").set({
      ...classicPayload,
      vin: "131A4",
    })
  );

  // Reject year before 1980
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("131A4-0000001").set({
      ...classicPayload,
      vin: "131A4-0000001",
      year: 1979,
    })
  );
});
