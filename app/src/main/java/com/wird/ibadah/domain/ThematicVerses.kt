package com.wird.ibadah.domain

import com.wird.ibadah.model.QuranFavorite
import com.wird.ibadah.model.QuranVerse
import com.wird.ibadah.model.ThematicVerseGroup
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import kotlin.random.Random

object ThematicVerses {

    data class PassageRange(val surah: Int, val first: Int, val last: Int)
    data class ThematicPassageSpec(
        val category: String,
        val glyph: String,
        val weight: Int,
        val ranges: List<PassageRange>
    )

    val embeddedGroups: List<ThematicVerseGroup> = listOf(
        ThematicVerseGroup(
            category = "معرفة الحقيقة والعقيدة",
            glyph = "compass",
            weight = 38,
            verses = listOf(
                QuranVerse("ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", "الفاتحة", 1, 6),
                QuranVerse("ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ", "البقرة", 2, 2),
                QuranVerse("إِنَّ هَٰذَا ٱلْقُرْءَانَ يَهْدِى لِلَّتِى هِىَ أَقْوَمُ وَيُبَشِّرُ ٱلْمُؤْمِنِينَ ٱلَّذِينَ يَعْمَلُونَ ٱلصَّٰلِحَٰتِ أَنَّ لَهُمْ أَجْرًا كَبِيرًا", "الإسراء", 17, 9),
                QuranVerse("يَهْدِى بِهِ ٱللَّهُ مَنِ ٱتَّبَعَ رِضْوَٰنَهُۥ سُبُلَ ٱلسَّلَٰمِ وَيُخْرِجُهُم مِّنَ ٱلظُّلُمَٰتِ إِلَى ٱلنُّورِ بِإِذْنِهِۦ وَيَهْدِيهِمْ إِلَىٰ صِرَٰطٍ مُّسْتَقِيمٍ", "المائدة", 5, 16),
                QuranVerse("وَإِلَٰهُكُمْ إِلَٰهٌ وَٰحِدٌ ۖ لَّآ إِلَٰهَ إِلَّا هُوَ ٱلرَّحْمَٰنُ ٱلرَّحِيمُ", "البقرة", 2, 163),
                QuranVerse("شَهِدَ ٱللَّهُ أَنَّهُۥ لَآ إِلَٰهَ إِلَّا هُوَ وَٱلْمَلَٰٓئِكَةُ وَأُو۟لُوا۟ ٱلْعِلْمِ قَآئِمًۢا بِٱلْقِسْطِ ۚ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْعَزِيزُ ٱلْحَكِيمُ", "آل عمران", 3, 18),
                QuranVerse("ذَٰلِكُمُ ٱللَّهُ رَبُّكُمْ ۖ لَآ إِلَٰهَ إِلَّا هُوَ ۖ خَٰلِقُ كُلِّ شَىْءٍ فَٱعْبُدُوهُ ۚ وَهُوَ عَلَىٰ كُلِّ شَىْءٍ وَكِيلٌ", "الأنعام", 6, 102),
                QuranVerse("أَفَمَن يَخْلُقُ كَمَن لَّا يَخْلُقُ ۗ أَفَلَا تَذَكَّرُونَ", "النحل", 16, 17),
                QuranVerse("وَمَآ أَرْسَلْنَا مِن قَبْلِكَ مِن رَّسُولٍ إِلَّا نُوحِىٓ إِلَيْهِ أَنَّهُۥ لَآ إِلَٰهَ إِلَّآ أَنَا۠ فَٱعْبُدُونِ", "الأنبياء", 21, 25),
                QuranVerse("مَا ٱتَّخَذَ ٱللَّهُ مِن وَلَدٍ وَمَا كَانَ مَعَهُۥ مِنْ إِلَٰهٍ ۚ إِذًا لَّذَهَبَ كُلُّ إِلَٰهٍۭ بِمَا خَلَقَ وَلَعَلَا بَعْضُهُمْ عَلَىٰ بَعْضٍ ۚ سُبْحَٰنَ ٱللَّهِ عَمَّا يَصِفُونَ", "المؤمنون", 23, 91),
                QuranVerse("ٱللَّهُ نُورُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۚ مَثَلُ نُورِهِۦ كَمِشْكَوٰةٍ فِيهَا مِصْبَاحٌ ۖ ٱلْمِصْبَاحُ فِى زُجَاجَةٍ ۖ ٱلزُّجَاجَةُ كَأَنَّهَا كَوْكَبٌ دُرِّىٌّ يُوقَدُ مِن شَجَرَةٍ مُّبَٰرَكَةٍ زَيْتُونَةٍ لَّا شَرْقِيَّةٍ وَلَا غَرْبِيَّةٍ يَكَادُ زَيْتُهَا يُضِىٓءُ وَلَوْ لَمْ تَمْسَسْهُ نَارٌ ۚ نُّورٌ عَلَىٰ نُورٍ ۗ يَهْدِى ٱللَّهُ لِنُورِهِۦ مَن يَشَآءُ ۚ وَيَضْرِبُ ٱللَّهُ ٱلْأَمْثَٰلَ لِلنَّاسِ ۗ وَٱللَّهُ بِكُلِّ شَىْءٍ عَلِيمٌ", "النور", 24, 35),
                QuranVerse("ٱللَّهُ خَٰلِقُ كُلِّ شَىْءٍ ۖ وَهُوَ عَلَىٰ كُلِّ شَىْءٍ وَكِيلٌ", "الزمر", 39, 62),
                QuranVerse("فَاطِرُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۚ جَعَلَ لَكُم مِّنْ أَنفُسِكُمْ أَزْوَٰجًا وَمِنَ ٱلْأَنْعَٰمِ أَزْوَٰجًا ۖ يَذْرَؤُكُمْ فِيهِ ۚ لَيْسَ كَمِثْلِهِۦ شَىْءٌ ۖ وَهُوَ ٱلسَّمِيعُ ٱلْبَصِيرُ", "الشورى", 42, 11),
                QuranVerse("هُوَ ٱلْأَوَّلُ وَٱلْءَاخِرُ وَٱلظَّٰهِرُ وَٱلْبَاطِنُ ۖ وَهُوَ بِكُلِّ شَىْءٍ عَلِيمٌ", "الحديد", 57, 3),
                QuranVerse("هُوَ ٱللَّهُ ٱلَّذِى لَآ إِلَٰهَ إِلَّا هُوَ ۖ عَٰلِمُ ٱلْغَيْبِ وَٱلشَّهَٰدَةِ ۖ هُوَ ٱلرَّحْمَٰنُ ٱلرَّحِيمُ", "الحشر", 59, 22),
                QuranVerse("هُوَ ٱللَّهُ ٱلَّذِى لَآ إِلَٰهَ إِلَّا هُوَ ٱلْمَلِكُ ٱلْقُدُّوسُ ٱلسَّلَٰمُ ٱلْمُؤْمِنُ ٱلْمُهَيْمِنُ ٱلْعَزِيزُ ٱلْجَبَّارُ ٱلْمُتَكَبِّرُ ۚ سُبْحَٰنَ ٱللَّهِ عَمَّا يُشْرِكُونَ", "الحشر", 59, 23),
                QuranVerse("هُوَ ٱللَّهُ ٱلْخَٰلِقُ ٱلْبَارِئُ ٱلْمُصَوِّرُ ۖ لَهُ ٱلْأَسْمَآءُ ٱلْحُسْنَىٰ ۚ يُسَبِّحُ لَهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۖ وَهُوَ ٱلْعَزِيزُ ٱلْحَكِيمُ", "الحشر", 59, 24),
                QuranVerse("قُلْ هُوَ ٱللَّهُ أَحَدٌ", "الإخلاص", 112, 1),
                QuranVerse("ٱللَّهُ ٱلصَّمَدُ", "الإخلاص", 112, 2),
                QuranVerse("لَمْ يَلِدْ وَلَمْ يُولَدْ", "الإخلاص", 112, 3),
                QuranVerse("وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", "الإخلاص", 112, 4)
            )
        ),
        ThematicVerseGroup(
            category = "التذكير والمواعظ",
            glyph = "bell-ring",
            weight = 22,
            verses = listOf(
                QuranVerse("وَذَكِّرْ فَإِنَّ ٱلذِّكْرَىٰ تَنفَعُ ٱلْمُؤْمِنِينَ", "الذاريات", 51, 55),
                QuranVerse("فَٱذْكُرُونِىٓ أَذْكُرْكُمْ وَٱشْكُرُوا۟ لِى وَلَا تَكْفُرُونِ", "البقرة", 2, 152),
                QuranVerse("وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ۖ وَلَئِن كَفَرْتُمْ إِنَّ عَذَابِى لَشَدِيدٌ", "إبراهيم", 14, 7),
                QuranVerse("إِنَّ ٱللَّهَ لَا يُغَيِّرُ مَا بِقَوْمٍ حَتَّىٰ يُغَيِّرُوا۟ مَا بِأَنفُسِهِمْ", "الرعد", 13, 11),
                QuranVerse("ٱلَّذِينَ يُنفِقُونَ فِى ٱلسَّرَّآءِ وَٱلضَّرَّآءِ وَٱلْكَٰظِمِينَ ٱلْغَيْظَ وَٱلْعَافِينَ عَنِ ٱلنَّاسِ ۗ وَٱللَّهُ يُحِبُّ ٱلْمُحْسِنِينَ", "آل عمران", 3, 134),
                QuranVerse("وَلَا تَسْتَوِى ٱلْحَسَنَةُ وَلَا ٱلسَّيِّئَةُ ۚ ٱدْفَعْ بِٱلَّتِى هِىَ أَحْسَنُ فَإِذَا ٱلَّذِى بَيْنَكَ وَبَيْنَهُۥ عَدَٰوَةٌ كَأَنَّهُۥ وَلِىٌّ حَمِيمٌ", "فصلت", 41, 34),
                QuranVerse("ٱجْتَنِبُوا۟ كَثِيرًا مِّنَ ٱلظَّنِّ إِنَّ بَعْضَ ٱلظَّنِّ إِثْمٌ ۖ وَلَا تَجَسَّسُوا۟ وَلَا يَغْتَب بَّعْضُكُم بَعْضًا", "الحجرات", 49, 12),
                QuranVerse("إِنَّا خَلَقْنَٰكُم مِّن ذَكَرٍ وَأُنثَىٰ وَجَعَلْنَٰكُمْ شُعُوبًا وَقَبَآئِلَ لِتَعَارَفُوٓا۟ ۚ إِنَّ أَكْرَمَكُمْ عِندَ ٱللَّهِ أَتْقَىٰكُمْ", "الحجرات", 49, 13),
                QuranVerse("قَدْ أَفْلَحَ مَن تَزَكَّىٰ", "الأعلى", 87, 14),
                QuranVerse("وَذَكَرَ ٱسْمَ رَبِّهِۦ فَصَلَّىٰ", "الأعلى", 87, 15),
                QuranVerse("قَدْ أَفْلَحَ مَن زَكَّىٰهَا", "الشمس", 91, 9),
                QuranVerse("وَقَدْ خَابَ مَن دَسَّىٰهَا", "الشمس", 91, 10),
                QuranVerse("فَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُۥ", "الزلزلة", 99, 7),
                QuranVerse("وَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ شَرًّا يَرَهُۥ", "الزلزلة", 99, 8),
                QuranVerse("إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّٰلِحَٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ", "العصر", 103, 3),
                QuranVerse("يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱتَّقُوا۟ ٱللَّهَ وَقُولُوا۟ قَوْلًا سَدِيدًا", "الأحزاب", 33, 70),
                QuranVerse("ٱتْلُ مَآ أُوحِىَ إِلَيْكَ مِنَ ٱلْكِتَٰبِ وَأَقِمِ ٱلصَّلَوٰةَ ۖ إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ ۗ وَلَذِكْرُ ٱللَّهِ أَكْبَرُ", "العنكبوت", 29, 45)
            )
        ),
        ThematicVerseGroup(
            category = "الحكمة والتزكية والتقرب",
            glyph = "heart-handshake",
            weight = 15,
            verses = listOf(
                QuranVerse("وَإِذَا سَأَلَكَ عِبَادِى عَنِّى فَإِنِّى قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ ٱلدَّاعِ إِذَا دَعَانِ ۖ فَلْيَسْتَجِيبُوا۟ لِى وَلْيُؤْمِنُوا۟ بِى لَعَلَّهُمْ يَرْشُدُونَ", "البقرة", 2, 186),
                QuranVerse("وَلَقَدْ خَلَقْنَا ٱلْإِنسَٰنَ وَنَعْلَمُ مَا تُوَسْوِسُ بِهِۦ نَفْسُهُۥ ۖ وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ ٱلْوَرِيدِ", "ق", 50, 16),
                QuranVerse("وَذَكِّرْ فَإِنَّ ٱلذِّكْرَىٰ تَنفَعُ ٱلْمُؤْمِنِينَ", "الذاريات", 51, 55),
                QuranVerse("إِنَّنِىٓ أَنَا ٱللَّهُ لَآ إِلَٰهَ إِلَّآ أَنَا۠ فَٱعْبُدْنِى وَأَقِمِ ٱلصَّلَوٰةَ لِذِكْرِىٓ", "طه", 20, 14),
                QuranVerse("وَٱلَّذِينَ جَٰهَدُوا۟ فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا ۚ وَإِنَّ ٱللَّهَ لَمَعَ ٱلْمُحْسِنِينَ", "العنكبوت", 29, 69),
                QuranVerse("وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ ۚ وَٱللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ", "الحديد", 57, 4),
                QuranVerse("قُلْ يَٰعِبَادِ ٱلَّذِينَ ءَامَنُوا۟ ٱتَّقُوا۟ رَبَّكُمْ ۚ لِلَّذِينَ أَحْسَنُوا۟ فِى هَٰذِهِ ٱلدُّنْيَا حَسَنَةٌ ۗ وَأَرْضُ ٱللَّهِ وَٰسِعَةٌ ۗ إِنَّمَا يُوَفَّى ٱلصَّٰبِرُونَ أَجْرَهُم بِغَيْرِ حِسَابٍ", "الزمر", 39, 10),
                QuranVerse("يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱسْتَعِينُوا۟ بِٱلصَّبْرِ وَٱلصَّلَوٰةِ ۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ", "البقرة", 2, 153),
                QuranVerse("قُلْ يَٰعِبَادِىَ ٱلَّذِينَ أَسْرَفُوا۟ عَلَىٰٓ أَنفُسِهِمْ لَا تَقْنَطُوا۟ مِن رَّحْمَةِ ٱللَّهِ ۚ إِنَّ ٱللَّهَ يَغْفِرُ ٱلذُّنُوبَ جَمِيعًا ۚ إِنَّهُۥ هُوَ ٱلْغَفُورُ ٱلرَّحِيمُ", "الزمر", 39, 53),
                QuranVerse("لِيُنفِقْ ذُو سَعَةٍ مِّن سَعَتِهِۦ ۖ وَمَن قُدِرَ عَلَيْهِ رِزْقُهُۥ فَلْيُنفِقْ مِمَّآ ءَاتَىٰهُ ٱللَّهُ ۚ لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا مَآ ءَاتَىٰهَا ۚ سَيَجْعَلُ ٱللَّهُ بَعْدَ عُسْرٍ يُسْرًا", "الطلاق", 65, 7),
                QuranVerse("ٱلَّذِينَ ءَامَنُوا۟ وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ ٱللَّهِ ۗ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ", "الرعد", 13, 28),
                QuranVerse("فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", "الشرح", 94, 5),
                QuranVerse("أَلَآ إِنَّ أَوْلِيَآءَ ٱللَّهِ لَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ يَحْزَنُونَ", "يونس", 10, 62),
                QuranVerse("كَلَّا لَا تُطِعْهُ وَٱسْجُدْ وَٱقْتَرِب", "العلق", 96, 19),
                QuranVerse("يَٰٓأَيَّتُهَا ٱلنَّفْسُ ٱلْمُطْمَئِنَّةُ ۝ ٱرْجِعِىٓ إِلَىٰ رَبِّكِ رَاضِيَةً مَّرْضِيَّةً ۝ فَٱدْخُلِى فِى عِبَٰدِى ۝ وَٱدْخُلِى جَنَّتِى", "الفجر", 89, 27)
            )
        ),
        ThematicVerseGroup(
            category = "التعليم والأحكام العملية",
            glyph = "book-open-check",
            weight = 10,
            verses = listOf(
                QuranVerse("فَتَعَٰلَى ٱللَّهُ ٱلْمَلِكُ ٱلْحَقُّ ۗ وَلَا تَعْجَلْ بِٱلْقُرْءَانِ مِن قَبْلِ أَن يُقْضَىٰٓ إِلَيْكَ وَحْيُهُۥ ۖ وَقُل رَّبِّ زِدْنِى عِلْمًا", "طه", 20, 114),
                QuranVerse("أَمَّنْ هُوَ قَٰنِتٌ ءَانَآءَ ٱلَّيْلِ سَاجِدًا وَقَآئِمًا يَحْذَرُ ٱلْءَاخِرَةَ وَيَرْجُوا۟ رَحْمَةَ رَبِّهِۦ ۗ قُلْ هَلْ يَسْتَوِى ٱلَّذِينَ يَعْلَمُونَ وَٱلَّذِينَ لَا يَعْلَمُونَ ۗ إِنَّمَا يَتَذَكَّرُ أُو۟لُوا۟ ٱلْأَلْبَٰبِ", "الزمر", 39, 9),
                QuranVerse("يُؤْتِى ٱلْحِكْمَةَ مَن يَشَآءُ ۚ وَمَن يُؤْتَ ٱلْحِكْمَةَ فَقَدْ أُوتِىَ خَيْرًا كَثِيرًا ۗ وَمَا يَذَّكَّرُ إِلَّآ أُو۟لُوا۟ ٱلْأَلْبَٰبِ", "البقرة", 2, 269),
                QuranVerse("ٱدْعُ إِلَىٰ سَبِيلِ رَبِّكَ بِٱلْحِكْمَةِ وَٱلْمَوْعِظَةِ ٱلْحَسَنَةِ ۖ وَجَٰدِلْهُم بِٱلَّتِى هِىَ أَحْسَنُ ۚ إِنَّ رَبَّكَ هُوَ أَعْلَمُ بِمَن ضَلَّ عَن سَبِيلِهِۦ ۖ وَهُوَ أَعْلَمُ بِٱلْمُهْتَدِينَ", "النحل", 16, 125),
                QuranVerse("يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوٓا۟ إِذَا قِيلَ لَكُمْ تَفَسَّحُوا۟ فِى ٱلْمَجَٰلِسِ فَٱفْسَحُوا۟ يَفْسَحِ ٱللَّهُ لَكُمْ ۖ وَإِذَا قِيلَ ٱنشُزُوا۟ فَٱنشُزُوا۟ يَرْفَعِ ٱللَّهُ ٱلَّذِينَ ءَامَنُوا۟ مِنكُمْ وَٱلَّذِينَ أُوتُوا۟ ٱلْعِلْمَ دَرَجَٰتٍ ۚ وَٱللَّهُ بِمَا تَعْمَلُونَ خَبِيرٌ", "المجادلة", 58, 11),
                QuranVerse("وَمَآ أَرْسَلْنَا مِن قَبْلِكَ إِلَّا رِجَالًا نُّوحِىٓ إِلَيْهِمْ ۚ فَسْـَٔلُوٓا۟ أَهْلَ ٱلذِّكْرِ إِن كُنتُمْ لَا تَعْلَمُونَ", "النحل", 16, 43),
                QuranVerse("إِنَّ ٱللَّهَ يَأْمُرُ بِٱلْعَدْلِ وَٱلْإِحْسَٰنِ وَإِيتَآئِ ذِى ٱلْقُرْبَىٰ وَيَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ وَٱلْبَغْىِ ۚ يَعِظُكُمْ لَعَلَّكُمْ تَذَكَّرُونَ", "النحل", 16, 90),
                QuranVerse("وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوٓا۟ إِلَّآ إِيَّاهُ وَبِٱلْوَٰلِدَيْنِ إِحْسَٰنًا ۚ إِمَّا يَبْلُغَنَّ عِندَكَ ٱلْكِبَرَ أَحَدُهُمَآ أَوْ كِلَاهُمَا فَلَا تَقُل لَّهُمَآ أُفٍّ وَلَا تَنْهَرْهُمَا وَقُل لَّهُمَا قَوْلًا كَرِيمًا", "الإسراء", 17, 23),
                QuranVerse("وَلَا تَقْفُ مَا لَيْسَ لَكَ بِهِۦ عِلْمٌ ۚ إِنَّ ٱلسَّمْعَ وَٱلْبَصَرَ وَٱلْفُؤَادَ كُلُّ أُو۟لَٰٓئِكَ كَانَ عَنْهُ مَسْـُٔولًا", "الإسراء", 17, 36),
                QuranVerse("يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوٓا۟ إِن جَآءَكُمْ فَاسِقٌۢ بِنَبَإٍ فَتَبَيَّنُوٓا۟ أَن تُصِيبُوا۟ قَوْمًۢا بِجَهَٰلَةٍ فَتُصْبِحُوا۟ عَلَىٰ مَا فَعَلْتُمْ نَٰدِمِينَ", "الحجرات", 49, 6),
                QuranVerse("إِنَّ ٱللَّهَ يَأْمُرُكُمْ أَن تُؤَدُّوا۟ ٱلْأَمَٰنَٰتِ إِلَىٰٓ أَهْلِهَا وَإِذَا حَكَمْتُم بَيْنَ ٱلنَّاسِ أَن تَحْكُمُوا۟ بِٱلْعَدْلِ", "النساء", 4, 58),
                QuranVerse("كُونُوا۟ قَوَّٰمِينَ بِٱلْقِسْطِ شُهَدَآءَ لِلَّهِ وَلَوْ عَلَىٰٓ أَنفُسِكُمْ أَوِ ٱلْوَٰلِدَيْنِ وَٱلْأَقْرَبِينَ", "النساء", 4, 135),
                QuranVerse("كُونُوا۟ قَوَّٰمِينَ لِلَّهِ شُهَدَآءَ بِٱلْقِسْطِ ۖ وَلَا يَجْرِمَنَّكُمْ شَنَـَٔانُ قَوْمٍ عَلَىٰٓ أَلَّا تَعْدِلُوا۟ ۚ ٱعْدِلُوا۟ هُوَ أَقْرَبُ لِلتَّقْوَىٰ", "المائدة", 5, 8),
                QuranVerse("لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا ٱكْتَسَبَتْ", "البقرة", 2, 286),
                QuranVerse("لَن تَنَالُوا۟ ٱلْبِرَّ حَتَّىٰ تُنفِقُوا۟ مِمَّا تُحِبُّونَ ۚ وَمَا تُنفِقُوا۟ مِن شَىْءٍ فَإِنَّ ٱللَّهَ بِهِۦ عَلِيمٌ", "آل عمران", 3, 92),
                QuranVerse("وَأَنفِقُوا۟ فِى سَبِيلِ ٱللَّهِ وَلَا تُلْقُوا۟ بِأَيْدِيكُمْ إِلَى ٱلتَّهْلُكَةِ ۛ وَأَحْسِنُوٓا۟ ۛ إِنَّ ٱللَّهَ يُحِبُّ ٱلْمُحْسِنِينَ", "البقرة", 2, 195)
            )
        )
    )

    val thematicPassages = listOf(
        ThematicPassageSpec(
            "الحق والإيمان بالله", "scale", 36,
            listOf(
                PassageRange(2, 1, 5), PassageRange(2, 152, 157), PassageRange(2, 164, 167),
                PassageRange(2, 177, 177), PassageRange(2, 183, 187), PassageRange(2, 201, 202),
                PassageRange(2, 255, 257), PassageRange(2, 261, 274), PassageRange(2, 284, 286),
                PassageRange(3, 102, 110), PassageRange(3, 133, 139), PassageRange(3, 190, 200),
                PassageRange(4, 36, 40), PassageRange(4, 58, 59), PassageRange(4, 135, 136),
                PassageRange(5, 8, 10), PassageRange(5, 32, 32), PassageRange(5, 48, 48),
                PassageRange(5, 90, 100), PassageRange(6, 151, 153), PassageRange(6, 160, 165),
                PassageRange(9, 119, 120), PassageRange(10, 57, 64)
            )
        ),
        ThematicPassageSpec(
            "الحكمة والعدل والأخلاق", "scale-3d", 28,
            listOf(
                PassageRange(13, 19, 29), PassageRange(14, 24, 27), PassageRange(14, 35, 41),
                PassageRange(16, 90, 97), PassageRange(16, 125, 128), PassageRange(17, 23, 39),
                PassageRange(17, 70, 70)
            )
        ),
        ThematicPassageSpec(
            "التزكية والعمل الصالح", "sprout", 24,
            listOf(
                PassageRange(23, 1, 11), PassageRange(23, 57, 61), PassageRange(24, 21, 22),
                PassageRange(24, 27, 31), PassageRange(24, 35, 35), PassageRange(24, 58, 61),
                PassageRange(25, 63, 77), PassageRange(29, 2, 3), PassageRange(29, 45, 45),
                PassageRange(29, 69, 69), PassageRange(30, 20, 30), PassageRange(30, 41, 42),
                PassageRange(30, 54, 60), PassageRange(31, 12, 19), PassageRange(31, 20, 34),
                PassageRange(33, 35, 35), PassageRange(33, 70, 71), PassageRange(35, 15, 18),
                PassageRange(35, 27, 29), PassageRange(35, 32, 32)
            )
        ),
        ThematicPassageSpec(
            "القرب والرحمة والتفكر", "heart-handshake", 32,
            listOf(
                PassageRange(39, 9, 10), PassageRange(39, 17, 18), PassageRange(39, 22, 23),
                PassageRange(39, 53, 55), PassageRange(39, 62, 67), PassageRange(40, 60, 65),
                PassageRange(41, 30, 36), PassageRange(42, 13, 13), PassageRange(42, 15, 15),
                PassageRange(42, 36, 43), PassageRange(46, 13, 16), PassageRange(51, 20, 23),
                PassageRange(51, 55, 58), PassageRange(53, 32, 32), PassageRange(53, 39, 41),
                PassageRange(55, 1, 13), PassageRange(55, 26, 30), PassageRange(57, 3, 4),
                PassageRange(57, 20, 20), PassageRange(57, 25, 25), PassageRange(57, 28, 28),
                PassageRange(59, 18, 24), PassageRange(60, 8, 9), PassageRange(61, 2, 4),
                PassageRange(61, 10, 13), PassageRange(62, 9, 11), PassageRange(64, 11, 18),
                PassageRange(67, 2, 5), PassageRange(67, 15, 15), PassageRange(73, 8, 9),
                PassageRange(73, 20, 20), PassageRange(76, 8, 12), PassageRange(76, 22, 23),
                PassageRange(103, 1, 3)
            )
        )
    )

    fun buildThematicVerseGroups(quranRoot: JsonObject): List<ThematicVerseGroup> {
        val dataObj = quranRoot["data"]?.jsonObject ?: quranRoot
        val surahs: JsonArray = dataObj["surahs"]?.jsonArray ?: return embeddedGroups
        val lookup = HashMap<String, String>()
        val surahNames = HashMap<Int, String>()

        for (elem in surahs) {
            val sObj = elem.jsonObject
            val num = sObj["number"]?.jsonPrimitive?.intOrNull ?: continue
            val name = sObj["name"]?.jsonPrimitive?.content ?: num.toString()
            surahNames[num] = name
            val ayahs = sObj["ayahs"]?.jsonArray ?: continue
            for (ayahElem in ayahs) {
                val aObj = ayahElem.jsonObject
                val ayahNum = aObj["numberInSurah"]?.jsonPrimitive?.intOrNull
                    ?: aObj["number"]?.jsonPrimitive?.intOrNull
                    ?: continue
                val text = aObj["text"]?.jsonPrimitive?.content ?: continue
                lookup["$num:$ayahNum"] = text
            }
        }

        val groups = thematicPassages.map { spec ->
            val list = spec.ranges.flatMap { range ->
                (range.first..range.last).mapNotNull { ayah ->
                    val text = lookup["${range.surah}:$ayah"] ?: return@mapNotNull null
                    val sName = surahNames[range.surah] ?: range.surah.toString()
                    QuranVerse(
                        text = text,
                        surah = sName,
                        surahNumber = range.surah,
                        ayah = ayah,
                        category = spec.category
                    )
                }
            }
            ThematicVerseGroup(spec.category, spec.glyph, spec.weight, list)
        }
        return if (groups.sumOf { it.verses.size } >= 300) groups else embeddedGroups
    }

    fun pickVerse(groups: List<ThematicVerseGroup>, excludeRef: String? = null): QuranVerse {
        val nonEmpty = groups.filter { it.verses.isNotEmpty() }
        if (nonEmpty.isEmpty()) return embeddedGroups.first().verses.first().copy(category = embeddedGroups.first().category)
        val totalWeight = nonEmpty.sumOf { it.weight.coerceAtLeast(1) }
        var draw = Random.nextInt(totalWeight)
        var pickedGroup = nonEmpty.first()
        for (g in nonEmpty) {
            draw -= g.weight.coerceAtLeast(1)
            if (draw < 0) {
                pickedGroup = g
                break
            }
        }
        val candidates = pickedGroup.verses.filter { "${it.surah}:${it.ayah}" != excludeRef }
            .ifEmpty { pickedGroup.verses }
        val chosen = candidates[Random.nextInt(candidates.size)]
        return chosen.copy(category = pickedGroup.category)
    }

    fun findVerseByReference(groups: List<ThematicVerseGroup>, reference: String): QuranVerse? {
        for (g in groups) {
            val match = g.verses.firstOrNull { "${it.surah}:${it.ayah}" == reference }
            if (match != null) return match.copy(category = g.category)
        }
        return null
    }

    fun toggleFavorite(favorites: List<QuranFavorite>, verse: QuranVerse): List<QuranFavorite> {
        val id = "${verse.surah}:${verse.ayah}"
        val idx = favorites.indexOfFirst { it.id == id }
        return if (idx >= 0) {
            favorites.toMutableList().apply { removeAt(idx) }
        } else {
            listOf(
                QuranFavorite(
                    id = id,
                    surah = verse.surah,
                    surahNumber = verse.surahNumber,
                    ayah = verse.ayah,
                    text = verse.text,
                    category = verse.category,
                    addedAt = Instant.now().toString()
                )
            ) + favorites
        }
    }
}
