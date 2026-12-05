# Anime Powers — Forge 1.20.1 (47.3.0)

Mod พลังวิเศษสไตล์อนิเมะ: หยุดเวลา (The World / Sakuya), I AM ATOMIC, Hollow Purple, Kamehameha, Serious Punch, Shadow Army, Instant Transmission
ทุกเอฟเฟกต์วาดแบบ Procedural ในโค้ด (ไม่ต้องมีไฟล์โมเดล/เท็กซ์เจอร์ ยกเว้นสกินทหารเงา 1 ไฟล์ที่ใส่มาให้แล้ว)

## วิธี Build
1. ติดตั้ง **JDK 17**
2. โปรเจกต์นี้ไม่มี `gradlew` / `gradle-wrapper.jar` (เป็นไฟล์ binary) ให้เลือกอย่างใดอย่างหนึ่ง
   - ดาวน์โหลด **Forge MDK 1.20.1-47.3.0** จาก files.minecraftforge.net แล้วคัดลอก `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` มาวางทับในโฟลเดอร์นี้ หรือ
   - ติดตั้ง Gradle 8.1.1 แล้วรัน `gradle wrapper --gradle-version 8.1.1`
3. รัน
   - ทดลองในเกม: `./gradlew runClient`
   - สร้างไฟล์ mod: `./gradlew build` → ได้ jar ที่ `build/libs/animepowers-1.0.0.jar` (ใส่ในโฟลเดอร์ `mods` ของ Forge 1.20.1)
4. เปิดโปรเจกต์ด้วย IntelliJ IDEA (Import as Gradle project) ได้เลย

> หมายเหตุ: โค้ดชุดนี้ตรวจ syntax แล้ว แต่ **ยังไม่เคย compile กับ Forge จริง** (ผู้สร้างเข้าถึง Forge Maven ไม่ได้)
> หากมี error ตอน build ให้ส่ง log กลับมา แก้ได้ทันที

## ปุ่มลัด (เปลี่ยนได้ใน Options > Controls > Anime Powers)
| ปุ่ม | หน้าที่ |
|---|---|
| G | เปิดวงล้อเลือกพลัง (คลิกซ้าย = เลือก, คลิกขวา = เลือกและใช้ทันที, กด 1–8 = เลือกเร็ว) |
| V | ใช้พลังที่เลือกไว้ |
| B | สลับไปพลังถัดไป |

## รายการพลัง
| # | พลัง | ท่า / เอฟเฟกต์ | คูลดาวน์ |
|---|---|---|---|
| 1 | THE WORLD | หยุดเวลาในรัศมี 48 บล็อก 6 วิ จอกลับสี (invert) แล้วโลกซีดขาว-ดำ, นาฬิกายักษ์ทองหมุนแล้วหยุดที่ 12, ข้อความ "THE WORLD!", ทุกหมัดที่ตีระหว่างหยุดเวลาถูกเก็บไว้ ("MUDA xN!") แล้วระเบิดพร้อมกันตอนเวลาเดินต่อ (x1.5) | 30 วิ |
| 2 | Sakuya: Private Square | หยุดเวลา 8 วิ นาฬิกาสีฟ้าเดินแบบติ๊กๆ มีดเงินปรากฏล้อมศัตรูเป็นทรงกลมลอยนิ่ง แล้วพุ่งเข้าใส่พร้อมกันตอนเวลาเดินต่อ (ถ้าไม่มีศัตรูจะเป็นกำแพงมีดด้านหน้า) | 35 วิ |
| 3 | I AM ATOMIC | วงเวทม่วงหมุน 4 ชั้นบนพื้น เสาแสงพุ่งฟ้า ข้อความ "I... AM... ATOMIC!!!" แล้วระเบิดลูกยักษ์ ลูกไฟหลายชั้น คลื่นกระแทกบนพื้น และเมฆรูปเห็ด ทำลายภูมิประเทศเป็นหลุม (ผู้ใช้ไม่เจ็บ) | 60 วิ |
| 4 | Hollow Purple | ลูก Blue + Red โคจรเข้าหากัน ("Lapse: BLUE", "Reversal: RED") รวมเป็นลูกม่วง "HOLLOW: PURPLE" พุ่งไปข้างหน้าลบบล็อกทุกอย่างในทาง | 40 วิ |
| 5 | Serious Punch | ง้างหมัด แล้วคลื่นกระแทกรูปกรวยพุ่ง 38 บล็อก วงแหวนแรงอัดซ้อนกัน เสียงดัง กล้องสั่น ศัตรูกระเด็น | 25 วิ |
| 6 | Kamehameha | "KA… ME… HA… ME…" รวมพลังเป็นลูกฟ้า แล้วยิงลำแสงยักษ์ 3.5 วิ มีวงแหวนพลังวิ่งตามลำแสง เจาะภูมิประเทศ | 30 วิ |
| 7 | Shadow Army | "ARISE." เรียกทหารเงา 6 ตัว (โปร่งแสง ตาม่วง มีควัน/วิญญาณ) ตามคุณ ช่วยตีศัตรู อยู่ 60 วิ | 50 วิ |
| 8 | Instant Transmission | วาร์ปไปจุดที่มอง (สูงสุด 48 บล็อก) ทิ้งเส้นแสงและแฟลชไว้ | 4 วิ |

เอฟเฟกต์ร่วม: กล้องสั่น, จอแฟลช, ท่าแขนของผู้เล่น (ยกแขนขึ้น/เหยียดแขนยิงลำแสง — เห็นในมุมมองบุคคลที่ 3), HUD แสดงพลังที่เลือกและคูลดาวน์

## Config (`config/animepowers-common.toml`)
- `destroyTerrain` — ปิดเป็น `false` ถ้าไม่อยากให้พลังทำลายบล็อก
- `cooldownMultiplier` — ตั้ง 0 = ไม่มีคูลดาวน์ (โหมด Creative ไม่มีคูลดาวน์อยู่แล้ว)
- `time_stop.seconds / radius`, `atomic.radius / damage`

## คำสั่ง (ต้องเป็น OP)
- `/animepowers use <the_world|sakuya|atomic|hollow_purple|serious_punch|kamehameha|shadow_army|instant_transmission>`
- `/animepowers resetcooldown`

## ใส่เสียงของจริง (เช่น เสียง ZA WARUDO)
ตอนนี้ใช้เสียงในเกม (vanilla) ผสมกันเพื่อให้ได้ฟีล หากต้องการเสียงจริง:
1. วางไฟล์ `.ogg` ที่ `src/main/resources/assets/animepowers/sounds/`
2. สร้าง `sounds.json` ลงทะเบียนเสียง และใช้ `DeferredRegister<SoundEvent>` แล้วแทน `SoundEvents.XXX` ใน `PowerManager` / entity ต่างๆ

## โครงสร้างโค้ด
- `power/` — PowerType, PowerManager (การใช้พลัง+คูลดาวน์), TimeStopManager (ระบบหยุดเวลา), PowerUtil
- `entity/` — เอฟเฟกต์/ไทม์ไลน์ของแต่ละพลัง (AtomicBlast, HollowPurple, Kamehameha, Shockwave, TimeClock, Knife, ShadowSoldier)
- `client/render/` — FxShapes (ทรงกลม, วงแหวน, ลำแสง, ดาว ฯลฯ), FxRenderTypes (additive glow), FxRenderers (renderer ทุกพลัง)
- `client/` — ปุ่ม, HUD, วงล้อ (gui/PowerWheelScreen), กล้องสั่น, ท่าแขน, shader หยุดเวลา
- `network/` — แพ็กเก็ตใช้พลัง / คูลดาวน์ / หยุดเวลา / เอฟเฟกต์
