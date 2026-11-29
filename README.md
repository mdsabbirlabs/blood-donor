# Blood Donner (রক্তদাতা)

Java (Spring Boot) backend + React (Vite + Sass) frontend. No database: data is kept in memory and saved to `backend/data/*.json`.

## Run
**Backend** (Java 17+, Maven):
```
cd backend
mvn spring-boot:run        # http://localhost:8080
```
**Frontend** (Node 18+):
```
cd frontend
npm install
npm run dev                # http://localhost:5173  (proxies /api to :8080)
```

## Demo accounts / settings
- Admin: `admin` / `admin12345` (created automatically)
- OTP is shown on screen (demo mode) and printed in the backend console.
- Donation gap and "nearby" distance: `backend/src/main/resources/application.properties`
  (`donor.gap-days=120`, `donor.nearby-km=20`).

## OOP map
- Abstraction: `User` (abstract), `Repository`, `OTPSender`, `Notifier`
- Inheritance: `Member`, `Admin` extend `User`
- Encapsulation: private fields + getters/setters, BCrypt password hash
- Polymorphism: `getRole()/getDashboard()` overridden; `OTPSender` -> `ConsoleOTPSender` (SMS later)
- MySQL later: replace the `*Repository` classes only.

## AI and API features
1. **AI chatbot** (Info page): Bangla blood-donation assistant. Backend calls the Google Gemini API (`AiService`).
2. **AI request check**: when a receiver submits a request, Gemini rates urgency (Normal / Urgent / Critical) and spam risk. The receiver sees it, and the donor sees it in the contact request.
3. **Location API**: OpenStreetMap Nominatim turns GPS into an area name and auto-fills the form (`GeoService`).

Get a free Gemini key at https://aistudio.google.com/apikey, then:
1. Go to `backend/config/`, copy `secrets.properties.example` and rename the copy to `secrets.properties`.
2. Open it and put your key after `ai.api-key=` (no quotes). Save.
3. Start the backend normally (`mvn spring-boot:run`). No terminal command is needed again.

`secrets.properties` is git-ignored. **Before you zip or submit the project, delete that file** (or remove the key), so nobody else gets your key. Without a key the app still works; only the AI parts are switched off.
Model name is in `application.properties` (`ai.model`). If you see "model not found" in the backend console, change it.

## Accounts
- At signup the user chooses **donor** or **receiver**. Each account only sees and can use its own features (checked in the backend too).
- To test the full flow you need 2 normal accounts (one donor, one receiver) + the admin.
- Account page has **Delete account** (needs password). It also removes the profile, uploaded files, requests and notifications.

## New in this version (Batch 1)
1. **Hospital / blood bank account** (`Hospital extends User`). Signs up with an organisation name; the admin can press **Verify**, and donors then see a "verified hospital" badge on its requests.
2. **SOS broadcast.** A receiver or hospital presses **SOS**: every eligible donor within 5 km gets an alert and a contact request. If nobody accepts in 10 minutes the radius grows to 10 km, then 20 km (`SosService`, runs every minute).
3. **AI message paste.** Paste a WhatsApp / Facebook message and Gemini fills the request form (blood group, hospital, area, date). The user can still edit everything.
4. **Donation confirm.** After the donor accepts, the receiver presses **"রক্ত পেয়েছি"**: the donor's last donation date is updated, so the cooldown starts by itself, and the request is closed.

Old test data: delete `backend/data` once, because the account and request formats changed a little.
