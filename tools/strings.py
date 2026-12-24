# -*- coding: utf-8 -*-
"""Generates app/src/main/res/values*/strings.xml (UI strings) for 14 languages.

Run:  python tools/strings.py
Each row: key | en | tr | de | es | fr | it | pt | ru | ar | hi | in | ja | ko | zh
"""
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res')
LANGS = ['en', 'tr', 'de', 'es', 'fr', 'it', 'pt', 'ru', 'ar', 'hi', 'in', 'ja', 'ko', 'zh']

DATA = r"""
starter_tank_name|My Reef|Resifim|Mein Riff|Mi arrecife|Mon récif|La mia barriera|Meu recife|Мой риф|شعابي|मेरी रीफ़|Terumbuku|マイリーフ|나의 산호초|我的珊瑚礁
default_tank_name|Tank %1$d|Akvaryum %1$d|Becken %1$d|Acuario %1$d|Aquarium %1$d|Acquario %1$d|Aquário %1$d|Аквариум %1$d|حوض %1$d|टैंक %1$d|Akuarium %1$d|水槽 %1$d|수조 %1$d|鱼缸 %1$d
sleep_finished|Sleep timer finished. Good night.|Uyku zamanlayıcısı bitti. İyi geceler.|Schlaf-Timer beendet. Gute Nacht.|Temporizador terminado. Buenas noches.|Minuterie terminée. Bonne nuit.|Timer terminato. Buonanotte.|Timer encerrado. Boa noite.|Таймер сна завершён. Спокойной ночи.|انتهى مؤقت النوم. تصبح على خير.|स्लीप टाइमर समाप्त। शुभ रात्रि।|Pengatur waktu tidur selesai. Selamat tidur.|スリープタイマー終了。おやすみなさい。|수면 타이머 종료. 잘 자요.|睡眠定时结束。晚安。
not_enough_pearls|Not enough pearls|Yeterli inci yok|Nicht genug Perlen|No tienes suficientes perlas|Pas assez de perles|Perle insufficienti|Pérolas insuficientes|Недостаточно жемчуга|لا توجد لآلئ كافية|पर्याप्त मोती नहीं|Mutiara tidak cukup|真珠が足りません|진주가 부족해요|珍珠不足
ad_unavailable|No video available right now. Try again soon.|Şu an video yok. Birazdan tekrar dene.|Gerade kein Video verfügbar. Versuche es gleich noch einmal.|No hay vídeo disponible. Inténtalo pronto.|Aucune vidéo disponible. Réessaie bientôt.|Nessun video disponibile. Riprova tra poco.|Nenhum vídeo disponível. Tente em breve.|Видео сейчас недоступно. Попробуйте позже.|لا يوجد فيديو حاليًا. حاول قريبًا.|अभी कोई वीडियो नहीं। जल्द फिर कोशिश करें।|Video belum tersedia. Coba lagi nanti.|現在動画はありません。少し後でお試しください。|지금은 영상이 없어요. 잠시 후 다시 시도하세요.|暂无视频，请稍后再试。
ad_free_started|Enjoy 24 hours without ads!|24 saat reklamsız keyfini çıkar!|24 Stunden ohne Werbung!|¡Disfruta 24 horas sin anuncios!|Profite de 24 h sans pub !|Goditi 24 ore senza pubblicità!|Aproveite 24 horas sem anúncios!|24 часа без рекламы!|استمتع بـ 24 ساعة بلا إعلانات!|24 घंटे बिना विज्ञापन का आनंद लें!|Nikmati 24 jam tanpa iklan!|24時間広告なしでお楽しみください！|24시간 광고 없이 즐기세요!|享受 24 小时无广告！
store_unavailable|Store is not available right now|Mağaza şu an kullanılamıyor|Store gerade nicht verfügbar|La tienda no está disponible|Boutique indisponible|Store non disponibile|Loja indisponível no momento|Магазин сейчас недоступен|المتجر غير متاح حاليًا|स्टोर अभी उपलब्ध नहीं|Toko tidak tersedia saat ini|ストアは現在利用できません|지금은 스토어를 사용할 수 없어요|商店暂时不可用
tank_full|This tank is full|Bu akvaryum dolu|Dieses Becken ist voll|Este acuario está lleno|Cet aquarium est plein|Questo acquario è pieno|Este aquário está cheio|Аквариум заполнен|هذا الحوض ممتلئ|यह टैंक भर गया है|Akuarium ini penuh|この水槽はいっぱいです|수조가 가득 찼어요|鱼缸已满
tank_saved|Tank saved|Akvaryum kaydedildi|Becken gespeichert|Acuario guardado|Aquarium enregistré|Acquario salvato|Aquário salvo|Аквариум сохранён|تم حفظ الحوض|टैंक सहेजा गया|Akuarium disimpan|水槽を保存しました|수조를 저장했어요|鱼缸已保存
too_many_tanks|You can keep up to 12 tanks|En fazla 12 akvaryum tutabilirsin|Bis zu 12 Becken möglich|Puedes tener hasta 12 acuarios|Jusqu'à 12 aquariums|Puoi avere fino a 12 acquari|Você pode ter até 12 aquários|Можно хранить до 12 аквариумов|يمكنك الاحتفاظ بـ 12 حوضًا كحد أقصى|आप 12 टैंक तक रख सकते हैं|Maksimal 12 akuarium|水槽は最大12個まで|수조는 최대 12개까지|最多保存 12 个鱼缸
keep_one_tank|You need at least one tank|En az bir akvaryum olmalı|Mindestens ein Becken nötig|Necesitas al menos un acuario|Il faut au moins un aquarium|Serve almeno un acquario|Você precisa de pelo menos um aquário|Нужен хотя бы один аквариум|تحتاج إلى حوض واحد على الأقل|कम से कम एक टैंक ज़रूरी है|Minimal satu akuarium|水槽は最低1つ必要です|수조가 최소 하나 필요해요|至少需要一个鱼缸
mix_saved|Mix saved to favorites|Karışım favorilere eklendi|Mix in Favoriten gespeichert|Mezcla guardada en favoritos|Mix ajouté aux favoris|Mix salvato nei preferiti|Mix salvo nos favoritos|Микс сохранён в избранное|تم حفظ المزيج في المفضلة|मिक्स पसंदीदा में सहेजा गया|Campuran disimpan ke favorit|ミックスをお気に入りに保存しました|믹스를 즐겨찾기에 저장했어요|混音已保存到收藏
preset_rainy_night|Rainy Night|Yağmurlu Gece|Regennacht|Noche lluviosa|Nuit pluvieuse|Notte piovosa|Noite chuvosa|Дождливая ночь|ليلة ممطرة|बरसाती रात|Malam Hujan|雨の夜|비 오는 밤|雨夜
preset_ocean_dream|Ocean Dream|Okyanus Rüyası|Ozeantraum|Sueño oceánico|Rêve d'océan|Sogno d'oceano|Sonho do oceano|Океанский сон|حلم المحيط|सागर सपना|Mimpi Samudra|海の夢|바다의 꿈|海洋之梦
preset_cozy_cabin|Cozy Cabin|Sıcak Kulübe|Gemütliche Hütte|Cabaña acogedora|Chalet douillet|Baita accogliente|Cabana aconchegante|Уютный домик|كوخ دافئ|आरामदायक केबिन|Pondok Hangat|ぬくもり小屋|아늑한 오두막|温馨小屋
preset_deep_focus|Deep Focus|Derin Odak|Tiefe Konzentration|Concentración profunda|Concentration|Concentrazione|Foco profundo|Глубокий фокус|تركيز عميق|गहरा फ़ोकस|Fokus Mendalam|集中モード|깊은 집중|深度专注
preset_forest_morning|Forest Morning|Orman Sabahı|Waldmorgen|Mañana en el bosque|Matin en forêt|Mattino nel bosco|Manhã na floresta|Утро в лесу|صباح الغابة|जंगल की सुबह|Pagi di Hutan|森の朝|숲속의 아침|森林清晨
preset_zen_garden|Zen Garden|Zen Bahçesi|Zen-Garten|Jardín zen|Jardin zen|Giardino zen|Jardim zen|Дзен-сад|حديقة زن|ज़ेन गार्डन|Taman Zen|禅の庭|선 정원|禅意花园
preset_aquarium|Aquarium|Akvaryum|Aquarium|Acuario|Aquarium|Acquario|Aquário|Аквариум|حوض السمك|एक्वेरियम|Akuarium|アクアリウム|아쿠아리움|水族箱
unlocked_x|Unlocked: %1$s|Açıldı: %1$s|Freigeschaltet: %1$s|Desbloqueado: %1$s|Débloqué : %1$s|Sbloccato: %1$s|Desbloqueado: %1$s|Открыто: %1$s|تم فتح: %1$s|अनलॉक: %1$s|Terbuka: %1$s|解放: %1$s|잠금 해제: %1$s|已解锁：%1$s
sounds|Sounds|Sesler|Klänge|Sonidos|Sons|Suoni|Sons|Звуки|الأصوات|ध्वनियाँ|Suara|サウンド|사운드|声音
decorate|Decorate|Dekore et|Gestalten|Decorar|Décorer|Decora|Decorar|Оформить|تزيين|सजाएँ|Hias|デコレート|꾸미기|装饰
focus|Focus|Odak|Fokus|Enfoque|Focus|Focus|Foco|Фокус|تركيز|फ़ोकस|Fokus|集中|집중|专注
breathe|Breathe|Nefes|Atmen|Respirar|Respirer|Respira|Respirar|Дыхание|تنفّس|साँस|Napas|呼吸|호흡|呼吸
sleep|Sleep|Uyku|Schlaf|Dormir|Sommeil|Sonno|Dormir|Сон|نوم|नींद|Tidur|睡眠|수면|睡眠
my_tanks|My Tanks|Akvaryumlarım|Meine Becken|Mis acuarios|Mes aquariums|I miei acquari|Meus aquários|Мои аквариумы|أحواضي|मेरे टैंक|Akuariumku|マイ水槽|내 수조|我的鱼缸
collection|Collection|Koleksiyon|Sammlung|Colección|Collection|Collezione|Coleção|Коллекция|المجموعة|संग्रह|Koleksi|コレクション|컬렉션|收藏
settings|Settings|Ayarlar|Einstellungen|Ajustes|Paramètres|Impostazioni|Configurações|Настройки|الإعدادات|सेटिंग्स|Pengaturan|設定|설정|设置
tod_auto|Auto|Otomatik|Auto|Auto|Auto|Auto|Auto|Авто|تلقائي|ऑटो|Otomatis|自動|자동|自动
tod_day|Day|Gündüz|Tag|Día|Jour|Giorno|Dia|День|نهار|दिन|Siang|昼|낮|白天
tod_sunset|Sunset|Gün batımı|Sonnenuntergang|Atardecer|Coucher de soleil|Tramonto|Pôr do sol|Закат|غروب|सूर्यास्त|Senja|夕暮れ|노을|日落
tod_night|Night|Gece|Nacht|Noche|Nuit|Notte|Noite|Ночь|ليل|रात|Malam|夜|밤|夜晚
w_clear|Clear|Açık|Klar|Despejado|Clair|Sereno|Limpo|Ясно|صافٍ|साफ़|Cerah|晴れ|맑음|晴朗
w_rays|Sun rays|Işık hüzmeleri|Sonnenstrahlen|Rayos de sol|Rayons de soleil|Raggi di sole|Raios de sol|Солнечные лучи|أشعة الشمس|सूर्य किरणें|Sinar matahari|光の筋|햇살|阳光
w_rain|Rain|Yağmur|Regen|Lluvia|Pluie|Pioggia|Chuva|Дождь|مطر|बारिश|Hujan|雨|비|雨
w_storm|Storm|Fırtına|Gewitter|Tormenta|Orage|Temporale|Tempestade|Гроза|عاصفة|तूफ़ान|Badai|嵐|폭풍|暴风雨
w_snow|Snow|Kar|Schnee|Nieve|Neige|Neve|Neve|Снег|ثلج|बर्फ़|Salju|雪|눈|雪
owned|Owned|Sahipsin|Im Besitz|Obtenido|Possédé|Posseduto|Adquirido|Есть|مملوك|आपके पास|Dimiliki|所持|보유|已拥有
level_n|Lv %1$d|Sv %1$d|Lv %1$d|Nv %1$d|Niv %1$d|Liv %1$d|Nv %1$d|Ур %1$d|مستوى %1$d|स्तर %1$d|Lv %1$d|Lv %1$d|Lv %1$d|Lv %1$d
premium|Premium|Premium|Premium|Premium|Premium|Premium|Premium|Премиум|مميز|प्रीमियम|Premium|プレミアム|프리미엄|高级
tab_fish|Fish|Balık|Fische|Peces|Poissons|Pesci|Peixes|Рыбы|أسماك|मछलियाँ|Ikan|魚|물고기|鱼
tab_decor|Decor|Dekor|Deko|Decoración|Déco|Decori|Decoração|Декор|ديكور|सजावट|Dekorasi|装飾|장식|装饰
tab_plants|Plants|Bitkiler|Pflanzen|Plantas|Plantes|Piante|Plantas|Растения|نباتات|पौधे|Tanaman|水草|수초|水草
tab_ground|Ground|Zemin|Boden|Fondo|Sol|Fondo|Fundo|Грунт|القاع|तल|Dasar|底砂|바닥재|底沙
tab_water|Water|Su|Wasser|Agua|Eau|Acqua|Água|Вода|ماء|पानी|Air|水|물|水色
in_tank_n|In tank (%1$d) · tap to remove|Akvaryumda (%1$d) · çıkarmak için dokun|Im Becken (%1$d) · Tippen zum Entfernen|En el acuario (%1$d) · toca para quitar|Dans l'aquarium (%1$d) · touche pour retirer|Nell'acquario (%1$d) · tocca per rimuovere|No aquário (%1$d) · toque para remover|В аквариуме (%1$d) · нажмите, чтобы убрать|في الحوض (%1$d) · اضغط للإزالة|टैंक में (%1$d) · हटाने के लिए टैप करें|Di akuarium (%1$d) · ketuk untuk hapus|水槽内 (%1$d) · タップで外す|수조 안 (%1$d) · 탭하여 빼기|缸内 (%1$d) · 点按移除
cancel|Cancel|İptal|Abbrechen|Cancelar|Annuler|Annulla|Cancelar|Отмена|إلغاء|रद्द करें|Batal|キャンセル|취소|取消
save|Save|Kaydet|Speichern|Guardar|Enregistrer|Salva|Salvar|Сохранить|حفظ|सहेजें|Simpan|保存|저장|保存
smaller|Smaller|Küçült|Kleiner|Más pequeño|Plus petit|Più piccolo|Menor|Меньше|أصغر|छोटा|Perkecil|小さく|작게|缩小
bigger|Bigger|Büyüt|Größer|Más grande|Plus grand|Più grande|Maior|Больше|أكبر|बड़ा|Perbesar|大きく|크게|放大
flip|Flip|Çevir|Spiegeln|Voltear|Retourner|Capovolgi|Inverter|Отразить|قلب|पलटें|Balik|反転|뒤집기|翻转
delete|Delete|Sil|Löschen|Eliminar|Supprimer|Elimina|Excluir|Удалить|حذف|हटाएँ|Hapus|削除|삭제|删除
edit_hint|Tap an item to select it, drag to move it|Seçmek için bir öğeye dokun, taşımak için sürükle|Tippe ein Objekt an, ziehe es zum Verschieben|Toca un objeto para elegirlo, arrástralo para moverlo|Touche un objet pour le choisir, fais-le glisser pour le déplacer|Tocca un oggetto per sceglierlo, trascinalo per spostarlo|Toque num item para selecionar, arraste para mover|Нажмите на предмет, чтобы выбрать, тяните, чтобы переместить|اضغط على عنصر لتحديده واسحبه لنقله|चुनने के लिए टैप करें, हिलाने के लिए खींचें|Ketuk item untuk memilih, seret untuk memindah|タップで選択、ドラッグで移動|탭해서 선택, 드래그해서 이동|点按选择，拖动移动
reach_level|Reach level %1$d to unlock|Açmak için %1$d. seviyeye ulaş|Erreiche Level %1$d zum Freischalten|Alcanza el nivel %1$d para desbloquear|Atteins le niveau %1$d pour débloquer|Raggiungi il livello %1$d per sbloccare|Alcance o nível %1$d para desbloquear|Достигните уровня %1$d|صل إلى المستوى %1$d للفتح|अनलॉक के लिए स्तर %1$d तक पहुँचें|Capai level %1$d untuk membuka|レベル%1$dで解放|레벨 %1$d에 해제|达到 %1$d 级解锁
unlock_for|Unlock for %1$d|%1$d inciye aç|Für %1$d freischalten|Desbloquear por %1$d|Débloquer pour %1$d|Sblocca per %1$d|Desbloquear por %1$d|Открыть за %1$d|افتح مقابل %1$d|%1$d में अनलॉक करें|Buka dengan %1$d|%1$dで解放|%1$d로 해제|%1$d 解锁
watch_to_unlock|Watch a video to unlock|Açmak için video izle|Video ansehen zum Freischalten|Mira un vídeo para desbloquear|Regarde une vidéo pour débloquer|Guarda un video per sbloccare|Assista a um vídeo para desbloquear|Посмотреть видео и открыть|شاهد فيديو للفتح|अनलॉक के लिए वीडियो देखें|Tonton video untuk membuka|動画を見て解放|영상 보고 해제|观看视频解锁
get_premium|Get Premium|Premium al|Premium holen|Obtener Premium|Obtenir Premium|Ottieni Premium|Obter Premium|Получить Премиум|احصل على المميز|प्रीमियम लें|Dapatkan Premium|プレミアムを入手|프리미엄 받기|获取高级版
daily_title|Daily Pearls|Günlük İnciler|Tägliche Perlen|Perlas diarias|Perles du jour|Perle quotidiane|Pérolas diárias|Ежедневный жемчуг|لآلئ يومية|रोज़ाना मोती|Mutiara Harian|デイリー真珠|일일 진주|每日珍珠
daily_sub|Visit your reef every day for bigger gifts|Daha büyük hediyeler için her gün resifini ziyaret et|Besuche dein Riff täglich für größere Geschenke|Visita tu arrecife cada día para mejores regalos|Viens chaque jour pour de plus beaux cadeaux|Visita la barriera ogni giorno per regali migliori|Visite seu recife todo dia para presentes maiores|Заходите каждый день за подарками побольше|زر شعابك كل يوم لهدايا أكبر|बड़े उपहारों के लिए रोज़ आएँ|Kunjungi setiap hari untuk hadiah lebih besar|毎日来るとプレゼントが増えます|매일 방문하면 선물이 커져요|每天来访，礼物更丰厚
day_n|Day %1$d|%1$d. Gün|Tag %1$d|Día %1$d|Jour %1$d|Giorno %1$d|Dia %1$d|День %1$d|اليوم %1$d|दिन %1$d|Hari %1$d|%1$d日目|%1$d일차|第 %1$d 天
claim|Claim|Al|Abholen|Reclamar|Récupérer|Riscatta|Resgatar|Забрать|استلم|लें|Ambil|受け取る|받기|领取
come_back_tomorrow|Come back tomorrow for more!|Daha fazlası için yarın gel!|Komm morgen wieder!|¡Vuelve mañana por más!|Reviens demain !|Torna domani!|Volte amanhã para mais!|Возвращайтесь завтра!|عد غدًا للمزيد!|कल फिर आएँ!|Kembali besok!|また明日来てね！|내일 또 와요!|明天再来！
ok|OK|Tamam|OK|Aceptar|OK|OK|OK|ОК|حسنًا|ठीक है|OK|OK|확인|好的
level_up|LEVEL UP|SEVİYE ATLADIN|LEVEL UP|SUBES DE NIVEL|NIVEAU SUPÉRIEUR|LIVELLO SUPERIORE|SUBIU DE NÍVEL|НОВЫЙ УРОВЕНЬ|ترقية المستوى|लेवल अप|NAIK LEVEL|レベルアップ|레벨 업|升级
level_up_sub|New fish and decorations may be waiting in the collection|Koleksiyonda yeni balıklar ve süsler seni bekliyor olabilir|In der Sammlung warten vielleicht neue Fische und Deko|Puede que haya nuevos peces y adornos en la colección|De nouveaux poissons et décors t'attendent peut-être|Nuovi pesci e decori potrebbero aspettarti|Novos peixes e decorações podem estar esperando|В коллекции могут ждать новые рыбы и декор|قد تنتظرك أسماك وزينة جديدة في المجموعة|संग्रह में नई मछलियाँ और सजावट इंतज़ार कर सकती हैं|Ikan dan dekorasi baru mungkin menunggu|コレクションに新しい魚や装飾があるかも|컬렉션에 새 물고기와 장식이 기다릴지도요|收藏中可能有新的鱼和装饰
tank_stats|%1$d fish · %2$d items|%1$d balık · %2$d öğe|%1$d Fische · %2$d Objekte|%1$d peces · %2$d objetos|%1$d poissons · %2$d objets|%1$d pesci · %2$d oggetti|%1$d peixes · %2$d itens|Рыб: %1$d · предметов: %2$d|%1$d سمكة · %2$d عنصر|%1$d मछलियाँ · %2$d वस्तुएँ|%1$d ikan · %2$d item|魚 %1$d · アイテム %2$d|물고기 %1$d · 아이템 %2$d|%1$d 条鱼 · %2$d 件物品
new_tank|New tank|Yeni akvaryum|Neues Becken|Nuevo acuario|Nouvel aquarium|Nuovo acquario|Novo aquário|Новый аквариум|حوض جديد|नया टैंक|Akuarium baru|新しい水槽|새 수조|新鱼缸
rename|Rename|Yeniden adlandır|Umbenennen|Renombrar|Renommer|Rinomina|Renomear|Переименовать|إعادة تسمية|नाम बदलें|Ganti nama|名前を変更|이름 변경|重命名
delete_tank_q|Delete “%1$s”?|“%1$s” silinsin mi?|„%1$s“ löschen?|¿Eliminar «%1$s»?|Supprimer « %1$s » ?|Eliminare “%1$s”?|Excluir “%1$s”?|Удалить «%1$s»?|حذف “%1$s”؟|“%1$s” हटाएँ?|Hapus “%1$s”?|「%1$s」を削除しますか？|“%1$s”을(를) 삭제할까요?|删除“%1$s”？
collected_n|%1$d / %2$d collected|%1$d / %2$d toplandı|%1$d / %2$d gesammelt|%1$d / %2$d conseguidos|%1$d / %2$d collectés|%1$d / %2$d raccolti|%1$d / %2$d coletados|Собрано %1$d / %2$d|تم جمع %1$d / %2$d|%1$d / %2$d एकत्रित|%1$d / %2$d terkumpul|%1$d / %2$d 収集|%1$d / %2$d 수집|已收集 %1$d / %2$d
premium_pack|Premium Pack|Premium Paket|Premium-Paket|Pack Premium|Pack Premium|Pacchetto Premium|Pacote Premium|Премиум-набор|الحزمة المميزة|प्रीमियम पैक|Paket Premium|プレミアムパック|프리미엄 팩|高级礼包
premium_desc|Every rare fish, decoration and sound, forever. No ads included.|Tüm nadir balıklar, süsler ve sesler sonsuza dek. Reklamlar da kalkar.|Alle seltenen Fische, Deko und Klänge für immer. Ohne Werbung.|Todos los peces raros, adornos y sonidos para siempre. Sin anuncios.|Tous les poissons rares, décors et sons, pour toujours. Sans pub.|Tutti i pesci rari, decori e suoni per sempre. Senza pubblicità.|Todos os peixes raros, decorações e sons para sempre. Sem anúncios.|Все редкие рыбы, декор и звуки навсегда. Без рекламы.|كل الأسماك النادرة والزينة والأصوات للأبد، بلا إعلانات.|सभी दुर्लभ मछलियाँ, सजावट और ध्वनियाँ हमेशा के लिए। विज्ञापन नहीं।|Semua ikan langka, dekorasi, dan suara selamanya. Tanpa iklan.|すべてのレア魚・装飾・サウンドが永久に。広告もなし。|모든 희귀 물고기, 장식, 사운드를 영원히. 광고 제거 포함.|永久解锁所有稀有鱼、装饰和声音，并去除广告。
buy|Buy|Satın al|Kaufen|Comprar|Acheter|Acquista|Comprar|Купить|شراء|खरीदें|Beli|購入|구매|购买
one_time_note|One-time purchase. No subscription.|Tek seferlik ödeme. Abonelik yok.|Einmaliger Kauf. Kein Abo.|Compra única. Sin suscripción.|Achat unique. Sans abonnement.|Acquisto unico. Nessun abbonamento.|Compra única. Sem assinatura.|Разовая покупка. Без подписки.|شراء لمرة واحدة. بدون اشتراك.|एक बार की खरीदारी। कोई सदस्यता नहीं।|Sekali beli. Tanpa langganan.|買い切りです。定期購入ではありません。|한 번만 결제. 구독 아님.|一次性购买，无需订阅。
snd_aquarium|Aquarium|Akvaryum|Aquarium|Acuario|Aquarium|Acquario|Aquário|Аквариум|حوض السمك|एक्वेरियम|Akuarium|アクアリウム|아쿠아리움|水族箱
remove_ads|Remove Ads|Reklamları Kaldır|Werbung entfernen|Quitar anuncios|Supprimer les pubs|Rimuovi pubblicità|Remover anúncios|Убрать рекламу|إزالة الإعلانات|विज्ञापन हटाएँ|Hapus Iklan|広告を削除|광고 제거|移除广告
remove_ads_desc|A calm reef with no banners or video breaks, forever.|Sonsuza dek banner ve video arası olmadan sakin bir resif.|Ein ruhiges Riff ohne Banner oder Videopausen, für immer.|Un arrecife tranquilo sin banners ni vídeos, para siempre.|Un récif calme sans bannières ni vidéos, pour toujours.|Una barriera tranquilla senza banner né video, per sempre.|Um recife calmo sem banners nem vídeos, para sempre.|Спокойный риф без баннеров и видео навсегда.|شعاب هادئة بلا لافتات أو فيديوهات، للأبد.|बिना बैनर या वीडियो के शांत रीफ़, हमेशा के लिए।|Terumbu tenang tanpa banner atau video, selamanya.|バナーも動画もない静かなリーフを永久に。|배너와 영상 광고 없는 고요한 산호초, 영원히.|永久享受没有横幅和视频的宁静珊瑚礁。
ad_free_day|24h Ad-free|24 saat reklamsız|24 h werbefrei|24 h sin anuncios|24 h sans pub|24 ore senza pubblicità|24 h sem anúncios|24 ч без рекламы|24 ساعة بلا إعلانات|24 घंटे विज्ञापन-मुक्त|24 jam tanpa iklan|24時間広告なし|24시간 광고 없음|24 小时无广告
ad_free_day_desc|Watch one short video, then relax without ads for a day.|Kısa bir video izle, bir gün reklamsız rahatla.|Ein kurzes Video ansehen und einen Tag werbefrei entspannen.|Mira un vídeo corto y relájate un día sin anuncios.|Regarde une courte vidéo et détends-toi un jour sans pub.|Guarda un breve video e rilassati un giorno senza pubblicità.|Assista a um vídeo curto e relaxe um dia sem anúncios.|Посмотрите короткое видео и отдыхайте день без рекламы.|شاهد فيديو قصيرًا واسترخِ يومًا بلا إعلانات.|एक छोटा वीडियो देखें, फिर एक दिन बिना विज्ञापन आराम करें।|Tonton satu video singkat, lalu santai sehari tanpa iklan.|短い動画を1本見ると、1日広告なしでくつろげます。|짧은 영상 하나 보고 하루 동안 광고 없이 쉬세요.|观看一段短视频，即可一天无广告。
watch|Watch|İzle|Ansehen|Ver|Regarder|Guarda|Assistir|Смотреть|شاهد|देखें|Tonton|視聴|보기|观看
language|Language|Dil|Sprache|Idioma|Langue|Lingua|Idioma|Язык|اللغة|भाषा|Bahasa|言語|언어|语言
language_system|Phone language|Telefon dili|Telefonsprache|Idioma del teléfono|Langue du téléphone|Lingua del telefono|Idioma do telefone|Язык телефона|لغة الهاتف|फ़ोन की भाषा|Bahasa ponsel|端末の言語|휴대폰 언어|手机语言
ambience|Ambience|Atmosfer|Atmosphäre|Ambiente|Ambiance|Atmosfera|Ambiente|Атмосфера|الأجواء|माहौल|Suasana|雰囲気|분위기|氛围
performance|Performance & battery|Performans ve pil|Leistung & Akku|Rendimiento y batería|Performances et batterie|Prestazioni e batteria|Desempenho e bateria|Производительность и батарея|الأداء والبطارية|प्रदर्शन और बैटरी|Performa & baterai|パフォーマンスとバッテリー|성능 및 배터리|性能与电量
night_low_fps|Save battery at night|Gece pil tasarrufu|Nachts Akku sparen|Ahorrar batería de noche|Économiser la batterie la nuit|Risparmia batteria di notte|Economizar bateria à noite|Экономия батареи ночью|توفير البطارية ليلًا|रात में बैटरी बचाएँ|Hemat baterai di malam hari|夜間は省電力|밤에는 배터리 절약|夜间省电
tilt_parallax|Tilt parallax|Eğim efekti|Neige-Parallaxe|Paralaje al inclinar|Parallaxe d'inclinaison|Parallasse inclinazione|Paralaxe ao inclinar|Параллакс наклона|تأثير الإمالة|झुकाव पैरालैक्स|Paralaks miring|傾きパララックス|기울기 시차|倾斜视差
live_wallpaper|Live wallpaper|Canlı duvar kağıdı|Live-Hintergrund|Fondo animado|Fond d'écran animé|Sfondo animato|Papel de parede animado|Живые обои|خلفية حية|लाइव वॉलपेपर|Wallpaper hidup|ライブ壁紙|라이브 배경화면|动态壁纸
live_wallpaper_desc|Your reef, swimming on your home screen.|Resifin ana ekranında yüzsün.|Dein Riff schwimmt auf deinem Startbildschirm.|Tu arrecife nadando en tu pantalla de inicio.|Ton récif qui nage sur ton écran d'accueil.|La tua barriera sulla schermata Home.|Seu recife nadando na tela inicial.|Ваш риф на главном экране.|شعابك تسبح على شاشتك الرئيسية.|आपकी रीफ़, होम स्क्रीन पर तैरती हुई।|Terumbumu berenang di layar utama.|ホーム画面で泳ぐあなたのリーフ。|홈 화면에서 헤엄치는 나의 산호초.|让你的珊瑚礁在主屏幕上游动。
set_wallpaper|Set wallpaper|Duvar kağıdı yap|Als Hintergrund|Establecer fondo|Définir le fond|Imposta sfondo|Definir papel de parede|Установить обои|تعيين الخلفية|वॉलपेपर सेट करें|Pasang wallpaper|壁紙に設定|배경화면 설정|设为壁纸
purchases|Purchases|Satın alımlar|Käufe|Compras|Achats|Acquisti|Compras|Покупки|المشتريات|खरीदारी|Pembelian|購入|구매|购买项目
premium_owned|Premium is active. Thank you!|Premium aktif. Teşekkürler!|Premium ist aktiv. Danke!|Premium activo. ¡Gracias!|Premium actif. Merci !|Premium attivo. Grazie!|Premium ativo. Obrigado!|Премиум активен. Спасибо!|المميز مفعّل. شكرًا!|प्रीमियम सक्रिय है। धन्यवाद!|Premium aktif. Terima kasih!|プレミアム有効。ありがとう！|프리미엄 활성화. 감사해요!|高级版已启用，谢谢！
ads_removed|Ads removed|Reklamlar kaldırıldı|Werbung entfernt|Anuncios eliminados|Pubs supprimées|Pubblicità rimossa|Anúncios removidos|Реклама отключена|تمت إزالة الإعلانات|विज्ञापन हटाए गए|Iklan dihapus|広告削除済み|광고 제거됨|广告已移除
restore|Restore purchases|Satın alımları geri yükle|Käufe wiederherstellen|Restaurar compras|Restaurer les achats|Ripristina acquisti|Restaurar compras|Восстановить покупки|استعادة المشتريات|खरीदारी पुनर्स्थापित करें|Pulihkan pembelian|購入を復元|구매 복원|恢复购买
privacy|Privacy|Gizlilik|Datenschutz|Privacidad|Confidentialité|Privacy|Privacidade|Конфиденциальность|الخصوصية|गोपनीयता|Privasi|プライバシー|개인정보|隐私
privacy_options|Ad privacy options|Reklam gizlilik seçenekleri|Werbe-Datenschutzoptionen|Opciones de privacidad de anuncios|Options de confidentialité des pubs|Opzioni privacy annunci|Opções de privacidade de anúncios|Настройки конфиденциальности рекламы|خيارات خصوصية الإعلانات|विज्ञापन गोपनीयता विकल्प|Opsi privasi iklan|広告のプライバシー設定|광고 개인정보 옵션|广告隐私选项
privacy_policy|Privacy policy|Gizlilik politikası|Datenschutzerklärung|Política de privacidad|Politique de confidentialité|Informativa sulla privacy|Política de privacidade|Политика конфиденциальности|سياسة الخصوصية|गोपनीयता नीति|Kebijakan privasi|プライバシーポリシー|개인정보처리방침|隐私政策
rate_app|Rate Lumina Reef|Lumina Reef'i puanla|Lumina Reef bewerten|Valorar Lumina Reef|Noter Lumina Reef|Valuta Lumina Reef|Avaliar Lumina Reef|Оценить Lumina Reef|قيّم Lumina Reef|Lumina Reef को रेट करें|Beri nilai Lumina Reef|Lumina Reefを評価|Lumina Reef 평가하기|评价 Lumina Reef
about|About|Hakkında|Über|Acerca de|À propos|Informazioni|Sobre|О приложении|حول|परिचय|Tentang|このアプリについて|정보|关于
about_text|Lumina Reef is a calm, hand-crafted aquarium. Every fish, plant and sound is generated on your device, so it works fully offline.|Lumina Reef sakin, el yapımı bir akvaryum. Her balık, bitki ve ses cihazında üretilir; tamamen çevrimdışı çalışır.|Lumina Reef ist ein ruhiges, liebevoll gestaltetes Aquarium. Alle Fische, Pflanzen und Klänge entstehen auf deinem Gerät, komplett offline.|Lumina Reef es un acuario tranquilo y artesanal. Cada pez, planta y sonido se genera en tu dispositivo y funciona sin conexión.|Lumina Reef est un aquarium apaisant fait main. Poissons, plantes et sons sont générés sur ton appareil, entièrement hors ligne.|Lumina Reef è un acquario rilassante fatto a mano. Pesci, piante e suoni sono generati sul tuo dispositivo, anche offline.|Lumina Reef é um aquário calmo e artesanal. Cada peixe, planta e som é gerado no seu aparelho e funciona offline.|Lumina Reef — спокойный аквариум ручной работы. Рыбы, растения и звуки создаются прямо на устройстве и работают офлайн.|Lumina Reef حوض هادئ مصنوع بعناية. كل سمكة ونبتة وصوت يُولَّد على جهازك ويعمل دون اتصال.|Lumina Reef एक शांत, हस्तनिर्मित एक्वेरियम है। हर मछली, पौधा और ध्वनि आपके डिवाइस पर बनती है और ऑफ़लाइन चलती है।|Lumina Reef adalah akuarium tenang buatan tangan. Semua ikan, tanaman, dan suara dibuat di perangkatmu dan berjalan offline.|Lumina Reefは心やすらぐ手作りのアクアリウム。魚も水草もサウンドも端末内で生成され、オフラインで動きます。|Lumina Reef는 차분한 수제 아쿠아리움입니다. 모든 물고기, 식물, 사운드가 기기에서 만들어져 오프라인으로 작동해요.|Lumina Reef 是一个宁静的手工水族箱。所有鱼、植物和声音都在设备上生成，完全离线可用。
season_none|None|Yok|Keine|Ninguna|Aucune|Nessuna|Nenhuma|Нет|لا شيء|कोई नहीं|Tidak ada|なし|없음|无
season_spring|Spring|İlkbahar|Frühling|Primavera|Printemps|Primavera|Primavera|Весна|الربيع|वसंत|Semi|春|봄|春
season_summer|Summer|Yaz|Sommer|Verano|Été|Estate|Verão|Лето|الصيف|गर्मी|Panas|夏|여름|夏
season_autumn|Autumn|Sonbahar|Herbst|Otoño|Automne|Autunno|Outono|Осень|الخريف|शरद|Gugur|秋|가을|秋
season_winter|Winter|Kış|Winter|Invierno|Hiver|Inverno|Inverno|Зима|الشتاء|सर्दी|Dingin|冬|겨울|冬
fps_smooth|Smooth|Akıcı|Flüssig|Fluido|Fluide|Fluido|Suave|Плавно|سلس|स्मूथ|Mulus|なめらか|부드럽게|流畅
fps_balanced|Balanced|Dengeli|Ausgewogen|Equilibrado|Équilibré|Bilanciato|Equilibrado|Баланс|متوازن|संतुलित|Seimbang|バランス|균형|均衡
fps_saver|Battery saver|Pil tasarrufu|Akku sparen|Ahorro de batería|Économie|Risparmio|Economia|Экономия|توفير البطارية|बैटरी सेवर|Hemat baterai|省電力|배터리 절약|省电
sound_mixer|Sound Mixer|Ses Mikseri|Klangmixer|Mezclador de sonido|Mixeur de sons|Mixer suoni|Mixer de sons|Микшер звуков|خالط الأصوات|साउंड मिक्सर|Mixer Suara|サウンドミキサー|사운드 믹서|声音混合器
sleep_timer|Sleep timer|Uyku zamanlayıcısı|Schlaf-Timer|Temporizador|Minuterie|Timer sonno|Timer de sono|Таймер сна|مؤقت النوم|स्लीप टाइमर|Pengatur tidur|スリープタイマー|수면 타이머|睡眠定时
off|Off|Kapalı|Aus|No|Non|Off|Desligado|Выкл|إيقاف|बंद|Mati|オフ|끔|关
minutes_short|%1$d min|%1$d dk|%1$d Min.|%1$d min|%1$d min|%1$d min|%1$d min|%1$d мин|%1$d د|%1$d मि|%1$d mnt|%1$d分|%1$d분|%1$d 分钟
sleep_left|Fades out in %1$d min|%1$d dk sonra kısılacak|Blendet in %1$d Min. aus|Se apaga en %1$d min|S'éteint dans %1$d min|Si spegne tra %1$d min|Desliga em %1$d min|Затихнет через %1$d мин|يتلاشى خلال %1$d د|%1$d मि में धीमा होगा|Meredup dalam %1$d mnt|あと%1$d分でフェードアウト|%1$d분 후 서서히 꺼짐|%1$d 分钟后淡出
sleep_left_mmss|Fades out in %1$s|%1$s sonra kısılacak|Blendet aus in %1$s|Se apaga en %1$s|S'éteint dans %1$s|Si spegne tra %1$s|Desliga em %1$s|Затихнет через %1$s|يتلاشى خلال %1$s|%1$s में धीमा होगा|Meredup dalam %1$s|あと%1$sでフェードアウト|%1$s 후 꺼짐|%1$s 后淡出
presets|Presets|Hazır karışımlar|Vorlagen|Ajustes predefinidos|Préréglages|Preimpostazioni|Predefinições|Пресеты|إعدادات جاهزة|प्रीसेट|Preset|プリセット|프리셋|预设
favorites|Favorites|Favoriler|Favoriten|Favoritos|Favoris|Preferiti|Favoritos|Избранное|المفضلة|पसंदीदा|Favorit|お気に入り|즐겨찾기|收藏
save_mix|Save mix|Karışımı kaydet|Mix speichern|Guardar mezcla|Enregistrer le mix|Salva mix|Salvar mix|Сохранить микс|حفظ المزيج|मिक्स सहेजें|Simpan campuran|ミックスを保存|믹스 저장|保存混音
my_mix_n|My mix %1$d|Karışımım %1$d|Mein Mix %1$d|Mi mezcla %1$d|Mon mix %1$d|Il mio mix %1$d|Meu mix %1$d|Мой микс %1$d|مزيجي %1$d|मेरा मिक्स %1$d|Campuranku %1$d|マイミックス %1$d|내 믹스 %1$d|我的混音 %1$d
group_nature|Nature|Doğa|Natur|Naturaleza|Nature|Natura|Natureza|Природа|الطبيعة|प्रकृति|Alam|自然|자연|自然
group_noise|Noise|Gürültü|Rauschen|Ruido|Bruit|Rumore|Ruído|Шум|ضوضاء|नॉइज़|Derau|ノイズ|노이즈|噪音
group_music|Music|Müzik|Musik|Música|Musique|Musica|Música|Музыка|موسيقى|संगीत|Musik|音楽|음악|音乐
focus_break|BREAK|MOLA|PAUSE|DESCANSO|PAUSE|PAUSA|PAUSA|ПЕРЕРЫВ|استراحة|ब्रेक|ISTIRAHAT|休憩|휴식|休息
focus_focus|FOCUS|ODAK|FOKUS|ENFOQUE|FOCUS|FOCUS|FOCO|ФОКУС|تركيز|फ़ोकस|FOKUS|集中|집중|专注
sessions_n|%1$d sessions|%1$d seans|%1$d Einheiten|%1$d sesiones|%1$d sessions|%1$d sessioni|%1$d sessões|Сессий: %1$d|%1$d جلسات|%1$d सत्र|%1$d sesi|%1$dセッション|%1$d세션|%1$d 个番茄
focus_title|Focus with the reef|Resifle odaklan|Fokus mit dem Riff|Concéntrate con el arrecife|Concentre-toi avec le récif|Concentrati con la barriera|Foque com o recife|Фокус с рифом|ركّز مع الشعاب|रीफ़ के साथ फ़ोकस|Fokus bersama terumbu|リーフと集中|산호초와 함께 집중|与珊瑚礁一起专注
focus_desc|Work in calm sessions. A little coral grows while you focus; no ads will interrupt you.|Sakin seanslarla çalış. Sen odaklanırken küçük bir mercan büyür; hiçbir reklam bölmez.|Arbeite in ruhigen Einheiten. Eine kleine Koralle wächst, keine Werbung stört.|Trabaja en sesiones tranquilas. Un coral crece mientras te concentras; sin anuncios.|Travaille par sessions calmes. Un petit corail pousse pendant ce temps ; aucune pub.|Lavora in sessioni tranquille. Un piccolo corallo cresce; nessuna pubblicità.|Trabalhe em sessões calmas. Um coral cresce enquanto você foca; sem anúncios.|Работайте спокойными сессиями. Пока вы сосредоточены, растёт коралл; без рекламы.|اعمل في جلسات هادئة. ينمو مرجان صغير أثناء تركيزك، بلا إعلانات.|शांत सत्रों में काम करें। फ़ोकस के दौरान मूंगा बढ़ता है; कोई विज्ञापन नहीं।|Bekerja dalam sesi tenang. Karang kecil tumbuh saat kamu fokus; tanpa iklan.|静かなセッションで作業。集中中はサンゴが育ち、広告は出ません。|차분한 세션으로 일하세요. 집중하는 동안 산호가 자라고 광고는 없어요.|以平静的时段工作。专注时珊瑚会生长，不会有广告打扰。
start|Start|Başla|Start|Iniciar|Démarrer|Avvia|Iniciar|Старт|ابدأ|शुरू|Mulai|開始|시작|开始
pause|Pause|Duraklat|Pause|Pausa|Pause|Pausa|Pausar|Пауза|إيقاف مؤقت|रोकें|Jeda|一時停止|일시정지|暂停
reset|Reset|Sıfırla|Zurücksetzen|Reiniciar|Réinitialiser|Azzera|Redefinir|Сброс|إعادة ضبط|रीसेट|Atur ulang|リセット|초기화|重置
close|Close|Kapat|Schließen|Cerrar|Fermer|Chiudi|Fechar|Закрыть|إغلاق|बंद करें|Tutup|閉じる|닫기|关闭
breath_calm|Calm 4-6|Sakin 4-6|Ruhig 4-6|Calma 4-6|Calme 4-6|Calma 4-6|Calma 4-6|Спокойное 4-6|هادئ 4-6|शांत 4-6|Tenang 4-6|リラックス 4-6|차분 4-6|平静 4-6
breath_478|Sleepy 4-7-8|Uykulu 4-7-8|Schläfrig 4-7-8|Sueño 4-7-8|Sommeil 4-7-8|Sonno 4-7-8|Sono 4-7-8|Сонное 4-7-8|نعاس 4-7-8|नींद 4-7-8|Kantuk 4-7-8|眠り 4-7-8|잠 4-7-8|助眠 4-7-8
breath_box|Box 4-4-4-4|Kare 4-4-4-4|Box 4-4-4-4|Cuadrada 4-4-4-4|Carrée 4-4-4-4|Quadrata 4-4-4-4|Quadrada 4-4-4-4|Квадрат 4-4-4-4|مربع 4-4-4-4|बॉक्स 4-4-4-4|Kotak 4-4-4-4|ボックス 4-4-4-4|박스 4-4-4-4|方块 4-4-4-4
breathe_title|Breathe with the jellyfish|Denizanasıyla nefes al|Atme mit der Qualle|Respira con la medusa|Respire avec la méduse|Respira con la medusa|Respire com a água-viva|Дышите с медузой|تنفّس مع قنديل البحر|जेलीफ़िश के साथ साँस लें|Bernapas bersama ubur-ubur|クラゲと呼吸しよう|해파리와 함께 호흡해요|与水母一起呼吸
breathe_desc|Follow the glowing bell: it grows as you breathe in and shrinks as you breathe out.|Parlayan çanı takip et: nefes alırken büyür, verirken küçülür.|Folge der leuchtenden Glocke: Sie wächst beim Einatmen und schrumpft beim Ausatmen.|Sigue la campana luminosa: crece al inspirar y se encoge al espirar.|Suis la cloche lumineuse : elle grandit à l'inspiration et rétrécit à l'expiration.|Segui la campana luminosa: cresce quando inspiri e si riduce quando espiri.|Siga o sino brilhante: cresce quando você inspira e encolhe quando expira.|Следите за светящимся куполом: он растёт на вдохе и сжимается на выдохе.|اتبع الجرس المضيء: يكبر عند الشهيق ويصغر عند الزفير.|चमकती घंटी का पालन करें: साँस लेने पर बढ़ती है, छोड़ने पर सिकुड़ती है।|Ikuti lonceng bercahaya: membesar saat menarik napas dan mengecil saat menghembus.|光る傘に合わせて。吸うと大きく、吐くと小さくなります。|빛나는 갓을 따라가세요. 들이쉬면 커지고 내쉬면 작아져요.|跟随发光的伞盖：吸气时变大，呼气时变小。
breathe_ready|Press start when you're ready|Hazır olunca başla'ya bas|Drücke Start, wenn du bereit bist|Pulsa iniciar cuando estés listo|Appuie sur démarrer quand tu es prêt|Premi avvia quando sei pronto|Toque em iniciar quando estiver pronto|Нажмите «Старт», когда будете готовы|اضغط ابدأ عندما تكون مستعدًا|तैयार हों तो शुरू दबाएँ|Tekan mulai saat siap|準備ができたら開始|준비되면 시작을 누르세요|准备好后点击开始
inhale|Breathe in|Nefes al|Einatmen|Inspira|Inspire|Inspira|Inspire|Вдох|شهيق|साँस लें|Tarik napas|吸って|들이쉬기|吸气
hold|Hold|Tut|Halten|Mantén|Retiens|Trattieni|Segure|Задержка|احبس|रोकें|Tahan|止めて|멈추기|屏息
exhale|Breathe out|Nefes ver|Ausatmen|Espira|Expire|Espira|Expire|Выдох|زفير|साँस छोड़ें|Hembuskan|吐いて|내쉬기|呼气
cycles_n|%1$d / %2$d breaths|%1$d / %2$d nefes|%1$d / %2$d Atemzüge|%1$d / %2$d respiraciones|%1$d / %2$d respirations|%1$d / %2$d respiri|%1$d / %2$d respirações|%1$d / %2$d дыханий|%1$d / %2$d أنفاس|%1$d / %2$d साँसें|%1$d / %2$d napas|%1$d / %2$d 呼吸|%1$d / %2$d 호흡|%1$d / %2$d 次呼吸
sleep_title|Drift off to sleep|Uykuya dal|Sanft einschlafen|Duérmete suavemente|Glisse dans le sommeil|Scivola nel sonno|Adormeça suavemente|Погружение в сон|انجرف إلى النوم|नींद में खो जाएँ|Terlelap perlahan|眠りへ|잠에 빠져들기|安然入睡
sleep_desc|The reef dims to a quiet night, sounds fade out gently at the end. No ads, ever, in sleep mode.|Resif sessiz bir geceye bürünür, sesler sonunda yavaşça kısılır. Uyku modunda asla reklam yok.|Das Riff wird zur stillen Nacht, die Klänge blenden sanft aus. Im Schlafmodus nie Werbung.|El arrecife se oscurece y los sonidos se apagan suavemente. Nunca hay anuncios en modo sueño.|Le récif s'assombrit et les sons s'estompent doucement. Jamais de pub en mode sommeil.|La barriera si oscura e i suoni sfumano dolcemente. Mai pubblicità in modalità sonno.|O recife escurece e os sons somem suavemente. Nunca há anúncios no modo sono.|Риф погружается в тихую ночь, звуки плавно затихают. В режиме сна рекламы нет.|تخفت الشعاب إلى ليل هادئ وتتلاشى الأصوات بلطف. لا إعلانات أبدًا في وضع النوم.|रीफ़ शांत रात में बदल जाती है, ध्वनियाँ धीरे-धीरे मंद होती हैं। स्लीप मोड में कभी विज्ञापन नहीं।|Terumbu meredup menjadi malam tenang, suara memudar perlahan. Tanpa iklan di mode tidur.|リーフは静かな夜になり、サウンドはゆっくり消えます。スリープ中は広告なし。|산호초가 고요한 밤으로 어두워지고 소리가 천천히 사라져요. 수면 모드엔 광고가 없어요.|珊瑚礁渐入宁静夜色，声音最后缓缓淡出。睡眠模式绝无广告。
start_sleep|Start sleep|Uykuyu başlat|Schlaf starten|Empezar a dormir|Lancer le sommeil|Avvia sonno|Iniciar sono|Начать сон|ابدأ النوم|नींद शुरू करें|Mulai tidur|睡眠を開始|수면 시작|开始睡眠
good_night|Good night|İyi geceler|Gute Nacht|Buenas noches|Bonne nuit|Buonanotte|Boa noite|Спокойной ночи|تصبح على خير|शुभ रात्रि|Selamat tidur|おやすみなさい|잘 자요|晚安
wake_up|Stop|Durdur|Stopp|Detener|Arrêter|Ferma|Parar|Стоп|إيقاف|रोकें|Berhenti|停止|정지|停止
mood_label|Mood|Ruh hali|Stimmung|Ánimo|Humeur|Umore|Humor|Настроение|المزاج|मूड|Suasana hati|気分|기분|心情
mood_hungry|Hungry|Aç|Hungrig|Hambriento|Affamé|Affamato|Com fome|Голоден|جائع|भूखी|Lapar|おなかすいた|배고파요|饿了
mood_content|Content|Memnun|Zufrieden|Contento|Content|Contento|Contente|Доволен|راضٍ|संतुष्ट|Senang|ごきげん|만족|满足
mood_full|Full and happy|Tok ve mutlu|Satt und glücklich|Lleno y feliz|Repu et heureux|Sazio e felice|Satisfeito e feliz|Сыт и счастлив|شبعان وسعيد|पेट भरा और खुश|Kenyang dan bahagia|満腹でしあわせ|배부르고 행복해요|吃饱了很开心
mood_sleepy|Sleepy|Uykulu|Schläfrig|Somnoliento|Endormi|Assonnato|Sonolento|Сонный|نعسان|उनींदी|Mengantuk|ねむい|졸려요|困了
fish_name_hint|Give it a name|Bir isim ver|Gib ihm einen Namen|Ponle un nombre|Donne-lui un nom|Dagli un nome|Dê um nome|Дайте имя|أعطه اسمًا|इसे एक नाम दें|Beri nama|名前をつけよう|이름을 지어 주세요|给它起个名字
rarity_common|Common|Yaygın|Häufig|Común|Commun|Comune|Comum|Обычная|شائع|सामान्य|Umum|コモン|일반|普通
rarity_rare|Rare|Nadir|Selten|Rara|Rare|Rara|Rara|Редкая|نادر|दुर्लभ|Langka|レア|희귀|稀有
rarity_epic|Epic|Epik|Episch|Épica|Épique|Epica|Épica|Эпическая|ملحمي|महाकाव्य|Epik|エピック|에픽|史诗
rarity_legendary|Legendary|Efsanevi|Legendär|Legendaria|Légendaire|Leggendaria|Lendária|Легендарная|أسطوري|पौराणिक|Legendaris|レジェンド|전설|传说
photo|Photo|Fotoğraf|Foto|Foto|Photo|Foto|Foto|Фото|صورة|फ़ोटो|Foto|写真|사진|拍照
photo_saved|Photo saved to your gallery|Fotoğraf galeriye kaydedildi|Foto in der Galerie gespeichert|Foto guardada en la galería|Photo enregistrée dans la galerie|Foto salvata nella galleria|Foto salva na galeria|Фото сохранено в галерею|تم حفظ الصورة في المعرض|फ़ोटो गैलरी में सहेजी गई|Foto disimpan ke galeri|写真をギャラリーに保存しました|사진을 갤러리에 저장했어요|照片已保存到相册
photo_failed|Couldn't save the photo|Fotoğraf kaydedilemedi|Foto konnte nicht gespeichert werden|No se pudo guardar la foto|Impossible d'enregistrer la photo|Impossibile salvare la foto|Não foi possível salvar a foto|Не удалось сохранить фото|تعذر حفظ الصورة|फ़ोटो सहेजी नहीं जा सकी|Gagal menyimpan foto|写真を保存できませんでした|사진을 저장하지 못했어요|无法保存照片
tip_long_press|Tip: hold a fish to meet it, hold the water to tap the glass|İpucu: tanışmak için bir balığa basılı tut, cama vurmak için suya basılı tut|Tipp: Halte einen Fisch gedrückt, um ihn kennenzulernen, oder das Wasser, um ans Glas zu klopfen|Consejo: mantén pulsado un pez para conocerlo, o el agua para tocar el cristal|Astuce : appuie longuement sur un poisson pour le découvrir, ou sur l'eau pour tapoter la vitre|Suggerimento: tieni premuto un pesce per conoscerlo, o l'acqua per bussare al vetro|Dica: segure um peixe para conhecê-lo, ou a água para bater no vidro|Совет: удерживайте рыбку, чтобы познакомиться, или воду, чтобы постучать по стеклу|نصيحة: اضغط مطولًا على سمكة للتعرف عليها، أو على الماء للنقر على الزجاج|सुझाव: मछली से मिलने के लिए उसे दबाए रखें, काँच थपथपाने के लिए पानी को|Tips: tahan ikan untuk mengenalnya, tahan air untuk mengetuk kaca|ヒント：魚を長押しで紹介、水を長押しでガラスをノック|팁: 물고기를 길게 눌러 만나 보고, 물을 길게 눌러 유리를 두드려 보세요|提示：长按鱼儿认识它，长按水面轻敲玻璃
"""


def esc(s):
    s = s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    s = s.replace('\\', '\\\\').replace("'", "\\'").replace('"', '\\"')
    if s[:1] in '@?':
        s = '\\' + s
    return s


def main():
    rows = [l.split('|') for l in DATA.strip().splitlines() if l.strip()]
    for r in rows:
        assert len(r) == len(LANGS) + 1, (r[0], len(r))
    keys = [r[0] for r in rows]
    assert len(keys) == len(set(keys)), 'duplicate key'
    for i, lang in enumerate(LANGS):
        folder = 'values' if lang == 'en' else 'values-' + lang
        os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
        lines = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
        if lang == 'en':
            lines.append('    <string name="app_name" translatable="false">Lumina Reef</string>')
            lines.append('    <string name="developed_by" translatable="false">Developed by Maximasoft</string>')
        for r in rows:
            lines.append('    <string name="%s">%s</string>' % (r[0], esc(r[i + 1].strip())))
        lines.append('</resources>')
        with open(os.path.join(ROOT, folder, 'strings.xml'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(lines) + '\n')
    print('wrote', len(LANGS), 'languages,', len(rows), 'keys')


if __name__ == '__main__':
    main()
