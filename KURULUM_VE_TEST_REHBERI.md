# Kurulum ve Test Rehberi

## 1. Firebase kurulumu (bir kez)
1. Firebase Console'da proje oluştur, Android uygulamasını **paket adınla** ekle (debug için ayrı paket adı kullanmıyoruz).
2. **SHA-1:** Android Studio → Gradle paneli → app → Tasks → android → `signingReport` → `debug` SHA-1'ini
   Project settings → uygulaman → *Add fingerprint* ile ekle.
3. `google-services.json` dosyasını (SHA-1'i ekledikten SONRA) indirip `app/` klasörüne koy.
4. **Authentication → Sign-in method:** E-posta/Şifre ve Google'ı etkinleştir.
5. **Firestore Database → Create database** (Avrupa bölgesi).
6. **Firestore → Rules:** `firestore.rules` dosyasının içeriğini yapıştırıp **Publish** et.
7. **Firestore → Indexes → Composite:** `firestore.indexes.json` içindeki 3 indeksi oluştur
   (ya da uygulamayı çalıştırınca Logcat'te çıkan bağlantıları aç). Hazır olmaları birkaç dakika sürer.

## 2. Test senaryoları
**Hesap ve kupon**
- Kayıt ol → ana sayfaya geçmeli. Çıkış yap → giriş ekranına dönmeli. Google ile girişi de dene.
- Kupon ekle → listede görünmeli, profilde "Paylaşılan: 1, Puan: 10" olmalı.
- Aynı marka + aynı kodu tekrar ekle (büyük/küçük harf farklı olsa da) → kod alanında "zaten eklenmiş" hatası.

**Oylama (iki farklı hesap gerekir; ikinci hesabı emülatörde veya başka cihazda aç)**
- 2. hesapla "Çalıştı" oyu ver → sayaç 1 artmalı. "Çalışmadı"ya geç → çalıştı 0, çalışmadı 1 olmalı.
- Kupon sahibi hesapla oy ver → "Kendi kuponuna oy veremezsin" (butonlar zaten kapalı).
- Pasife alma: "çalışmadı" oyu 5'e ve "çalıştı"yı geçene kadar farklı hesaplarla oy ver → kupon ana akıştan kaybolmalı.
- Aynı kuponu iki kez şikayet et → ikincide "zaten şikayet ettin" mesajı.

**Çevrimdışı**
- Bir kuponu kaydet. Uçak modunu aç → Kaydedilenler listesi ve detay açılmalı (detayda "çevrimdışı kopya" uyarısı).

**Hatırlatma bildirimi**
1. Yarın biten bir kupon ekle ve kaydet (kaydederken bildirim iznini ver).
2. Hatırlatıcıyı beklemeden denemek için `KuponApp.onCreate()` içine geçici olarak
   `ReminderScheduler.runNow(this)` ekle, uygulamayı çalıştır, sonra satırı sil.
3. Bildirim "Bir kuponun süresi dolmak üzere" başlığıyla gelmeli.

**Yeni kupon bildirimi (FCM)**
- Firebase Console → Messaging → *Create your first campaign* → *Firebase Notification messages* →
  hedef olarak **Topic: `new_coupons`** seç ve gönder. (Telefonda giriş yapılmış olmalı.)
  Uygulama arka plandayken sistem, ön plandayken `KuponMessagingService` gösterir.

## 3. Bilinen sınırlar
- Puanlar istemci tarafında artar; kurallar yalnızca "+1 paylaşım, +10 puan" adımına izin verir ama
  kurnaz biri bu adımı kupon eklemeden tekrarlayabilir. Kurcalanamaz puan için sunucu tarafı
  (Cloud Functions, Blaze plan) gerekir.
- Mükerrer kupon kontrolü, doküman id'sine dayanır; kuralları atlayıp kendi id'siyle doküman
  yazmak isteyen biri engellenemez (kurallar id'nin özet olduğunu doğrulayamaz).
- Hatırlatma günde bir kez, yaklaşık 10:00'da çalışır; Android pil optimizasyonları saati kaydırabilir.
- FCM mesajını gönderen sunucu tarafı (ör. kupon eklenince otomatik bildirim) bu projede yok;
  şimdilik yalnızca konu aboneliği ve alıcı taraf hazır.
