# KK Foods — Split Architecture (Customer APK + Admin & Hotel Web Portal)

## Folder Layout
- **Root (`app/`)**: Dedicated **Customer Android App (APK)** — Kotlin, Jetpack Compose, Firebase Firestore, Google Sign-In, animated Madurai gopuram scooter splash, live order tracking, and Gemini voice/text AI chatbot.
- **`web-portal/backend/`**: **Django + Django REST Framework** backend with SQLite, Django Admin (`/admin/`), `seed_madurai` command, and optional Firestore sync so menu edits reflect in the Customer APK.
- **`web-portal/frontend/`**: **React + Vite** Admin Portal & Hotel Partner Portal in the KK Foods orange (`#EA580C`), white, and cream theme.

---

## 1. Run Django Backend (`web-portal/backend`)
```bash
cd web-portal/backend
python -m venv .venv
# Windows: .venv\Scripts\activate   |   Mac/Linux: source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
python manage.py makemigrations
python manage.py migrate
python manage.py createsuperuser
python manage.py seed_madurai
python manage.py runserver 8000
```
- Django Admin (manual full DB control): `http://127.0.0.1:8000/admin/`
- REST API root: `http://127.0.0.1:8000/api/`

*(To sync changes from Django directly to the Customer APK's Firestore database `ai-studio-android-kkfoods-9de3c07c-f504-4d5d-bf71-719a3b6f35a3`, download a Firebase Service Account JSON from Firebase Console for project `gen-lang-client-0157411216` and set `FIREBASE_SERVICE_ACCOUNT_PATH` in `.env`.)*

---

## 2. Run React Admin + Hotel Portal (`web-portal/frontend`)
```bash
cd web-portal/frontend
cp .env.example .env
npm install
npm run dev
```
Open `http://localhost:5173` in your PC browser.

---

## 3. Share the Customer APK Install Link
1. In AI Studio, open the **settings/export menu** and build/download the **APK** (or build via Android Studio: *Build → Build Bundle(s) / APK(s) → Build APK(s)*).
2. Upload `app-debug.apk` (or release APK) to **Google Drive**, **GitHub Releases**, or **Firebase App Distribution** and copy the download link.
3. Put that link in `web-portal/frontend/.env` as `VITE_APK_DOWNLOAD_URL=<your-link>` so hotels/customers can download the APK directly from the web portal header!
