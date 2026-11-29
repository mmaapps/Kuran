# Kelime sesleri — paket içi gerçek kayıtlar

Kaynak adayı: QuranHive Word-by-Word Audio Dataset — © QuranHive, CC BY 4.0.
https://quranhive.com ; qh@quranhive.com
https://huggingface.co/datasets/quranhive/quran_word_by_word_audio
https://huggingface.co/datasets/quranhive/quran_word_by_word_audio_mapping

Ses arşivi henüz alınmadı. Bu klasör otomatik TTS veya tahmini kayıt içermez.
Ses ve metin eşlemesi yapılırken özgün Tanzil XML kelimesi ve arşivin metin/konum eşlemesi kontrol edilmeli; durak işaretleri ve farklı tokenizasyon nedeniyle yalnız indeks eşitliği yeterli değildir.
Her doğrulanmış **Tanzil** kelimesi için üç alanlı kimlik (sûre, âyet, 1 tabanlı ham boşlukla ayrılmış kelime sırası), örneğin 001_001_002.
Aynı kimliğe sahip MP3 dosyası ve UTF-8 JSON yan dosyası:
`001_001_002.mp3`, `001_001_002.json`.
JSON şeması: {"metin":"<özgün Tanzil kelimesi>","dosya":"001_001_002.mp3"}.
Bu şema örneği gerçek eşleşme veya kayıt değildir.
Metin aynen eşleşmiyorsa oynatılmaz. Kayıtlar Android assets altında, MP3 sıkıştırılmadan paketlenmeli.
Kaynağın atfı ve lisansı ses paketi hazırlanırken Hakkında ekranında da gösterilmeli.
