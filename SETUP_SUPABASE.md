# Setup Supabase untuk Aplikasi Shoppie

## Langkah 1: Setup Database

1. Buka Supabase Dashboard: https://supabase.com/dashboard
2. Pilih project Anda
3. Pergi ke **SQL Editor**
4. Jalankan script `database_setup.sql` yang sudah disediakan

## Langkah 2: Setup Authentication Settings

1. Pergi ke **Authentication** → **Settings**
2. **PENTING**: Nonaktifkan **Enable Email Confirmations** untuk development
   - Atau jika ingin tetap aktif, pastikan email admin dikonfirmasi
3. Pastikan **Site URL** sudah diisi (bisa pakai `http://localhost` untuk development)

## Langkah 3: Buat Admin Account

### Opsi A: Via Dashboard (Recommended)

1. Pergi ke **Authentication** → **Users**
2. Klik **Add User** atau **Invite User**
3. Isi form:
   - **Email**: `admin@gmail.com`
   - **Password**: `Admin1234`
   - **Auto Confirm User**: ✅ **CENTANG** (sangat penting!)
4. Klik **Create User**

### Opsi B: Auto-Create via App

Aplikasi akan otomatis membuat admin saat login pertama kali dengan:
- Email: `admin@gmail.com`
- Password: `Admin1234`

**Catatan**: Pastikan email confirmation **DISABLED** agar auto-create bisa bekerja.

## Langkah 4: Test Login

1. Buka aplikasi
2. Login dengan:
   - Email: `admin@gmail.com`
   - Password: `Admin1234`
3. Jika berhasil, akan muncul badge "ADMIN" di profil

## Troubleshooting

### ❌ Error: "Invalid login credentials"
**Solusi:**
- Pastikan user admin sudah dibuat di Supabase Dashboard
- Pastikan password benar: `Admin1234` (case sensitive, huruf A besar)
- Coba hapus user dan buat ulang via Dashboard

### ❌ Error: "Email not confirmed"
**Solusi:**
- Nonaktifkan email confirmation di Auth Settings
- Atau konfirmasi email admin via Dashboard (Users → klik user → Confirm Email)

### ❌ Error: "User already registered"
**Solusi:**
- User sudah ada, gunakan password yang benar
- Atau reset password via Dashboard

### ❌ Error: "Failed to find HTTP client engine"
**Solusi:**
- Pastikan sudah sync Gradle
- Clean & Rebuild project
- Pastikan dependency Ktor sudah ditambahkan

## Cek Konfigurasi

Pastikan di `SupabaseClient.kt`:
- URL: `https://oplwrclctvpfobgewsat.supabase.co`
- Key: `sb_publishable_uN1oyQ_epXONCN9dwv4O1g_YFfegW15`

## Tips

1. **Untuk Development**: Nonaktifkan email confirmation agar lebih mudah testing
2. **Untuk Production**: Aktifkan email confirmation dan pastikan admin email sudah dikonfirmasi
3. **Password Admin**: Jangan ubah password di kode, gunakan `Admin1234` sesuai requirement


