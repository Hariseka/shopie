# Panduan Troubleshooting Gambar Produk

## Langkah 1: Cek URL Gambar di Database

1. **Buka Supabase Dashboard**
   - Login ke https://supabase.com/dashboard
   - Pilih project Anda

2. **Cek Tabel Products**
   - Klik menu **Table Editor** di sidebar kiri
   - Pilih tabel **products**
   - Cari produk yang gambarnya tidak muncul
   - Lihat kolom **image_url**

3. **Copy URL Gambar**
   - Klik pada kolom **image_url** untuk copy URL
   - Contoh URL yang benar:
     ```
     https://oplwrclctvpfobgewsat.supabase.co/storage/v1/object/public/product-images/{user_id}/{product_id}.jpg
     ```

## Langkah 2: Test URL Gambar di Browser

1. **Buka URL di Browser**
   - Paste URL yang sudah di-copy ke browser (Chrome/Firefox)
   - Tekan Enter

2. **Hasil yang Diharapkan:**
   - ✅ **Jika gambar muncul**: URL benar, masalah mungkin di aplikasi
   - ❌ **Jika muncul error 404/403**: Masalah di Storage atau permission

## Langkah 3: Cek Storage Bucket

1. **Buka Storage di Supabase**
   - Klik menu **Storage** di sidebar kiri
   - Pastikan ada bucket bernama **product-images**

2. **Cek Bucket Settings**
   - Klik bucket **product-images**
   - Pastikan **Public bucket** sudah diaktifkan (toggle ON)
   - Jika belum, klik toggle untuk mengaktifkan

3. **Cek File di Storage**
   - Klik folder sesuai **user_id** Anda
   - Pastikan file gambar ada di dalam folder
   - Format nama file: `{product_id}.jpg` atau `{product_id}.png`

## Langkah 4: Cek Storage Policies

1. **Buka Policies**
   - Di halaman Storage, klik tab **Policies**
   - Atau buka **SQL Editor** dan jalankan query berikut:

```sql
-- Cek policies yang ada
SELECT * FROM pg_policies 
WHERE tablename = 'objects' 
AND schemaname = 'storage';
```

2. **Pastikan Policy Ini Ada:**

```sql
-- Policy untuk public read (semua orang bisa baca)
CREATE POLICY "Public read images" 
ON storage.objects 
FOR SELECT 
USING (bucket_id IN ('product-images', 'profile-images', 'faq-images'));

-- Policy untuk authenticated upload
CREATE POLICY "Upload product image" 
ON storage.objects 
FOR INSERT 
WITH CHECK (
    bucket_id = 'product-images' 
    AND auth.uid()::text = (storage.foldername(name))[1]
);

-- Policy untuk update
CREATE POLICY "Update own images" 
ON storage.objects 
FOR UPDATE 
USING (auth.uid()::text = (storage.foldername(name))[1]);

-- Policy untuk delete
CREATE POLICY "Delete own images" 
ON storage.objects 
FOR DELETE 
USING (auth.uid()::text = (storage.foldername(name))[1]);
```

## Langkah 5: Perbaiki Masalah

### Masalah 1: Bucket Tidak Public

**Solusi:**
1. Buka Storage > product-images
2. Klik **Settings** (ikon gear)
3. Aktifkan toggle **Public bucket**
4. Klik **Save**

### Masalah 2: Policy Tidak Ada

**Solusi:**
1. Buka **SQL Editor** di Supabase
2. Jalankan query di Langkah 4
3. Pastikan semua policy sudah dibuat

### Masalah 3: File Tidak Ada di Storage

**Solusi:**
1. Upload ulang gambar produk
2. Atau upload manual melalui Storage UI:
   - Buka Storage > product-images
   - Klik **Upload file**
   - Pilih folder sesuai user_id
   - Upload gambar dengan nama: `{product_id}.jpg`

### Masalah 4: URL Salah di Database

**Solusi:**
1. Buka **SQL Editor**
2. Jalankan query untuk update URL:

```sql
-- Update URL gambar untuk produk tertentu
UPDATE products 
SET image_url = 'https://oplwrclctvpfobgewsat.supabase.co/storage/v1/object/public/product-images/{user_id}/{product_id}.jpg'
WHERE id = {product_id};
```

**Ganti:**
- `{user_id}` dengan user_id Anda (dari auth.users)
- `{product_id}` dengan ID produk

### Masalah 5: Path File Salah

**Format Path yang Benar:**
```
product-images/{user_id}/{product_id}.jpg
```

**Contoh:**
```
product-images/123e4567-e89b-12d3-a456-426614174000/1.jpg
```

## Langkah 6: Test di Aplikasi

1. **Restart Aplikasi**
   - Tutup aplikasi sepenuhnya
   - Buka lagi

2. **Refresh Halaman Produk**
   - Pull to refresh di halaman produk
   - Atau tutup dan buka lagi halaman produk

3. **Cek Log Error**
   - Buka Logcat di Android Studio
   - Filter dengan "Coil" atau "Image"
   - Lihat apakah ada error saat load gambar

## Langkah 7: Debug di Aplikasi

Jika masih belum muncul, tambahkan logging di kode:

1. **Cek URL di Logcat**
   - Tambahkan log di `ProductCard` untuk melihat URL yang digunakan
   - Pastikan URL benar

2. **Test dengan URL Manual**
   - Coba edit produk
   - Masukkan URL gambar dari internet (contoh: Unsplash)
   - Jika gambar dari internet muncul, masalahnya di Supabase Storage

## Checklist Cepat

- [ ] Bucket `product-images` sudah dibuat
- [ ] Bucket `product-images` sudah public
- [ ] Policy "Public read images" sudah ada
- [ ] File gambar ada di Storage dengan path yang benar
- [ ] URL gambar di database benar dan bisa diakses di browser
- [ ] Format path: `product-images/{user_id}/{product_id}.jpg`
- [ ] File extension benar (.jpg atau .png)

## Kontak Support

Jika masih belum berhasil:
1. Screenshot error di Logcat
2. Screenshot URL di database
3. Screenshot Storage bucket settings
4. Screenshot error di browser saat buka URL

