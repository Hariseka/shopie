# Setup Admin Account di Supabase

## Cara 1: Buat Admin via Supabase Dashboard (Recommended)

1. Buka Supabase Dashboard: https://supabase.com/dashboard
2. Pilih project Anda
3. Pergi ke **Authentication** → **Users**
4. Klik **Add User** atau **Invite User**
5. Isi:
   - Email: `admin@gmail.com`
   - Password: `Admin1234`
   - Auto Confirm User: **Centang** (penting!)
6. Klik **Create User**

## Cara 2: Buat Admin via SQL (Alternatif)

Jalankan query ini di SQL Editor di Supabase:

```sql
-- Buat user admin (jika belum ada)
-- Note: Ini hanya membuat user di auth.users, tidak membuat profile

-- Untuk membuat admin, gunakan Supabase Dashboard atau API
-- Karena password perlu di-hash dengan benar
```

## Cara 3: Auto-Create via App (Sudah diimplementasi)

Aplikasi akan otomatis membuat akun admin saat login pertama kali dengan:
- Email: `admin@gmail.com`
- Password: `Admin1234`

**Catatan Penting:**
- Pastikan **Email Confirmation** di Supabase Auth Settings **DISABLED** untuk development
- Atau pastikan admin email sudah dikonfirmasi
- Jika email confirmation enabled, cek email untuk konfirmasi

## Cek Settings Supabase Auth

1. Dashboard → **Authentication** → **Settings**
2. Pastikan:
   - **Enable Email Confirmations**: OFF (untuk development) atau ON (tapi konfirmasi email admin)
   - **Site URL**: Sesuaikan dengan aplikasi Anda

## Troubleshooting

### Error: "Invalid login credentials"
- Pastikan user admin sudah dibuat di Supabase
- Pastikan password benar: `Admin1234` (case sensitive)
- Coba buat ulang user admin via Dashboard

### Error: "Email not confirmed"
- Nonaktifkan email confirmation di Auth Settings
- Atau konfirmasi email admin via Dashboard

### Error: "User already registered"
- User sudah ada, gunakan password yang benar
- Atau hapus user dan buat ulang via Dashboard


