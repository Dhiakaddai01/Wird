import { sections, esc, number, icon, today } from "../common.js";

const verseGroups = [
  { category: "معرفة الحقيقة والعقيدة", glyph: "compass", weight: 38, verses: [
    { text: "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", surah: "الفاتحة", ayah: 6 },
    { text: "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ", surah: "البقرة", ayah: 2 },
    { text: "إِنَّ هَٰذَا ٱلْقُرْءَانَ يَهْدِى لِلَّتِى هِىَ أَقْوَمُ وَيُبَشِّرُ ٱلْمُؤْمِنِينَ ٱلَّذِينَ يَعْمَلُونَ ٱلصَّٰلِحَٰتِ أَنَّ لَهُمْ أَجْرًا كَبِيرًا", surah: "الإسراء", ayah: 9 },
    { text: "يَهْدِى بِهِ ٱللَّهُ مَنِ ٱتَّبَعَ رِضْوَٰنَهُۥ سُبُلَ ٱلسَّلَٰمِ وَيُخْرِجُهُم مِّنَ ٱلظُّلُمَٰتِ إِلَى ٱلنُّورِ بِإِذْنِهِۦ وَيَهْدِيهِمْ إِلَىٰ صِرَٰطٍ مُّسْتَقِيمٍ", surah: "المائدة", ayah: 16 },
    { text: "وَإِلَٰهُكُمْ إِلَٰهٌ وَٰحِدٌ ۖ لَّآ إِلَٰهَ إِلَّا هُوَ ٱلرَّحْمَٰنُ ٱلرَّحِيمُ", surah: "البقرة", ayah: 163 },
    { text: "شَهِدَ ٱللَّهُ أَنَّهُۥ لَآ إِلَٰهَ إِلَّا هُوَ وَٱلْمَلَٰٓئِكَةُ وَأُو۟لُوا۟ ٱلْعِلْمِ قَآئِمًۢا بِٱلْقِسْطِ ۚ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْعَزِيزُ ٱلْحَكِيمُ", surah: "آل عمران", ayah: 18 },
    { text: "ذَٰلِكُمُ ٱللَّهُ رَبُّكُمْ ۖ لَآ إِلَٰهَ إِلَّا هُوَ ۖ خَٰلِقُ كُلِّ شَىْءٍ فَٱعْبُدُوهُ ۚ وَهُوَ عَلَىٰ كُلِّ شَىْءٍ وَكِيلٌ", surah: "الأنعام", ayah: 102 },
    { text: "أَفَمَن يَخْلُقُ كَمَن لَّا يَخْلُقُ ۗ أَفَلَا تَذَكَّرُونَ", surah: "النحل", ayah: 17 },
    { text: "وَمَآ أَرْسَلْنَا مِن قَبْلِكَ مِن رَّسُولٍ إِلَّا نُوحِىٓ إِلَيْهِ أَنَّهُۥ لَآ إِلَٰهَ إِلَّآ أَنَا۠ فَٱعْبُدُونِ", surah: "الأنبياء", ayah: 25 },
    { text: "مَا ٱتَّخَذَ ٱللَّهُ مِن وَلَدٍ وَمَا كَانَ مَعَهُۥ مِنْ إِلَٰهٍ ۚ إِذًا لَّذَهَبَ كُلُّ إِلَٰهٍۭ بِمَا خَلَقَ وَلَعَلَا بَعْضُهُمْ عَلَىٰ بَعْضٍ ۚ سُبْحَٰنَ ٱللَّهِ عَمَّا يَصِفُونَ", surah: "المؤمنون", ayah: 91 },
    { text: "ٱللَّهُ نُورُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۚ مَثَلُ نُورِهِۦ كَمِشْكَوٰةٍ فِيهَا مِصْبَاحٌ ۖ ٱلْمِصْبَاحُ فِى زُجَاجَةٍ ۖ ٱلزُّجَاجَةُ كَأَنَّهَا كَوْكَبٌ دُرِّىٌّ يُوقَدُ مِن شَجَرَةٍ مُّبَٰرَكَةٍ زَيْتُونَةٍ لَّا شَرْقِيَّةٍ وَلَا غَرْبِيَّةٍ يَكَادُ زَيْتُهَا يُضِىٓءُ وَلَوْ لَمْ تَمْسَسْهُ نَارٌ ۚ نُّورٌ عَلَىٰ نُورٍ ۗ يَهْدِى ٱللَّهُ لِنُورِهِۦ مَن يَشَآءُ ۚ وَيَضْرِبُ ٱللَّهُ ٱلْأَمْثَٰلَ لِلنَّاسِ ۗ وَٱللَّهُ بِكُلِّ شَىْءٍ عَلِيمٌ", surah: "النور", ayah: 35 },
    { text: "ٱللَّهُ خَٰلِقُ كُلِّ شَىْءٍ ۖ وَهُوَ عَلَىٰ كُلِّ شَىْءٍ وَكِيلٌ", surah: "الزمر", ayah: 62 },
    { text: "فَاطِرُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۚ جَعَلَ لَكُم مِّنْ أَنفُسِكُمْ أَزْوَٰجًا وَمِنَ ٱلْأَنْعَٰمِ أَزْوَٰجًا ۖ يَذْرَؤُكُمْ فِيهِ ۚ لَيْسَ كَمِثْلِهِۦ شَىْءٌ ۖ وَهُوَ ٱلسَّمِيعُ ٱلْبَصِيرُ", surah: "الشورى", ayah: 11 },
    { text: "هُوَ ٱلْأَوَّلُ وَٱلْءَاخِرُ وَٱلظَّٰهِرُ وَٱلْبَاطِنُ ۖ وَهُوَ بِكُلِّ شَىْءٍ عَلِيمٌ", surah: "الحديد", ayah: 3 },
    { text: "هُوَ ٱللَّهُ ٱلَّذِى لَآ إِلَٰهَ إِلَّا هُوَ ۖ عَٰلِمُ ٱلْغَيْبِ وَٱلشَّهَٰدَةِ ۖ هُوَ ٱلرَّحْمَٰنُ ٱلرَّحِيمُ", surah: "الحشر", ayah: 22 },
    { text: "هُوَ ٱللَّهُ ٱلَّذِى لَآ إِلَٰهَ إِلَّا هُوَ ٱلْمَلِكُ ٱلْقُدُّوسُ ٱلسَّلَٰمُ ٱلْمُؤْمِنُ ٱلْمُهَيْمِنُ ٱلْعَزِيزُ ٱلْجَبَّارُ ٱلْمُتَكَبِّرُ ۚ سُبْحَٰنَ ٱللَّهِ عَمَّا يُشْرِكُونَ", surah: "الحشر", ayah: 23 },
    { text: "هُوَ ٱللَّهُ ٱلْخَٰلِقُ ٱلْبَارِئُ ٱلْمُصَوِّرُ ۖ لَهُ ٱلْأَسْمَآءُ ٱلْحُسْنَىٰ ۚ يُسَبِّحُ لَهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ ۖ وَهُوَ ٱلْعَزِيزُ ٱلْحَكِيمُ", surah: "الحشر", ayah: 24 },
    { text: "قُلْ هُوَ ٱللَّهُ أَحَدٌ", surah: "الإخلاص", ayah: 1 },
    { text: "ٱللَّهُ ٱلصَّمَدُ", surah: "الإخلاص", ayah: 2 },
    { text: "لَمْ يَلِدْ وَلَمْ يُولَدْ", surah: "الإخلاص", ayah: 3 },
    { text: "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", surah: "الإخلاص", ayah: 4 },
  ] },
  { category: "التذكير والمواعظ", glyph: "bell-ring", weight: 22, verses: [
    { text: "وَذَكِّرْ فَإِنَّ ٱلذِّكْرَىٰ تَنفَعُ ٱلْمُؤْمِنِينَ", surah: "الذاريات", ayah: 55 },
    { text: "فَٱذْكُرُونِىٓ أَذْكُرْكُمْ وَٱشْكُرُوا۟ لِى وَلَا تَكْفُرُونِ", surah: "البقرة", ayah: 152 },
    { text: "وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ۖ وَلَئِن كَفَرْتُمْ إِنَّ عَذَابِى لَشَدِيدٌ", surah: "إبراهيم", ayah: 7 },
    { text: "إِنَّ ٱللَّهَ لَا يُغَيِّرُ مَا بِقَوْمٍ حَتَّىٰ يُغَيِّرُوا۟ مَا بِأَنفُسِهِمْ", surah: "الرعد", ayah: 11 },
    { text: "ٱلَّذِينَ يُنفِقُونَ فِى ٱلسَّرَّآءِ وَٱلضَّرَّآءِ وَٱلْكَٰظِمِينَ ٱلْغَيْظَ وَٱلْعَافِينَ عَنِ ٱلنَّاسِ ۗ وَٱللَّهُ يُحِبُّ ٱلْمُحْسِنِينَ", surah: "آل عمران", ayah: 134 },
    { text: "وَلَا تَسْتَوِى ٱلْحَسَنَةُ وَلَا ٱلسَّيِّئَةُ ۚ ٱدْفَعْ بِٱلَّتِى هِىَ أَحْسَنُ فَإِذَا ٱلَّذِى بَيْنَكَ وَبَيْنَهُۥ عَدَٰوَةٌ كَأَنَّهُۥ وَلِىٌّ حَمِيمٌ", surah: "فصلت", ayah: 34 },
    { text: "ٱجْتَنِبُوا۟ كَثِيرًا مِّنَ ٱلظَّنِّ إِنَّ بَعْضَ ٱلظَّنِّ إِثْمٌ ۖ وَلَا تَجَسَّسُوا۟ وَلَا يَغْتَب بَّعْضُكُم بَعْضًا", surah: "الحجرات", ayah: 12 },
    { text: "إِنَّا خَلَقْنَٰكُم مِّن ذَكَرٍ وَأُنثَىٰ وَجَعَلْنَٰكُمْ شُعُوبًا وَقَبَآئِلَ لِتَعَارَفُوٓا۟ ۚ إِنَّ أَكْرَمَكُمْ عِندَ ٱللَّهِ أَتْقَىٰكُمْ", surah: "الحجرات", ayah: 13 },
    { text: "قَدْ أَفْلَحَ مَن تَزَكَّىٰ", surah: "الأعلى", ayah: 14 },
    { text: "وَذَكَرَ ٱسْمَ رَبِّهِۦ فَصَلَّىٰ", surah: "الأعلى", ayah: 15 },
    { text: "قَدْ أَفْلَحَ مَن زَكَّىٰهَا", surah: "الشمس", ayah: 9 },
    { text: "وَقَدْ خَابَ مَن دَسَّىٰهَا", surah: "الشمس", ayah: 10 },
    { text: "فَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُۥ", surah: "الزلزلة", ayah: 7 },
    { text: "وَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ شَرًّا يَرَهُۥ", surah: "الزلزلة", ayah: 8 },
    { text: "إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّٰلِحَٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ", surah: "العصر", ayah: 3 },
    { text: "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱتَّقُوا۟ ٱللَّهَ وَقُولُوا۟ قَوْلًا سَدِيدًا", surah: "الأحزاب", ayah: 70 },
    { text: "ٱتْلُ مَآ أُوحِىَ إِلَيْكَ مِنَ ٱلْكِتَٰبِ وَأَقِمِ ٱلصَّلَوٰةَ ۖ إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ ۗ وَلَذِكْرُ ٱللَّهِ أَكْبَرُ", surah: "العنكبوت", ayah: 45 },
  ] },
  { category: "الحكمة والتزكية والتقرب", glyph: "heart-handshake", weight: 15, verses: [
    { text: "وَإِذَا سَأَلَكَ عِبَادِى عَنِّى فَإِنِّى قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ ٱلدَّاعِ إِذَا دَعَانِ ۖ فَلْيَسْتَجِيبُوا۟ لِى وَلْيُؤْمِنُوا۟ بِى لَعَلَّهُمْ يَرْشُدُونَ", surah: "البقرة", ayah: 186 },
    { text: "وَلَقَدْ خَلَقْنَا ٱلْإِنسَٰنَ وَنَعْلَمُ مَا تُوَسْوِسُ بِهِۦ نَفْسُهُۥ ۖ وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ ٱلْوَرِيدِ", surah: "ق", ayah: 16 },
    { text: "وَذَكِّرْ فَإِنَّ ٱلذِّكْرَىٰ تَنفَعُ ٱلْمُؤْمِنِينَ", surah: "الذاريات", ayah: 55 },
    { text: "إِنَّنِىٓ أَنَا ٱللَّهُ لَآ إِلَٰهَ إِلَّآ أَنَا۠ فَٱعْبُدْنِى وَأَقِمِ ٱلصَّلَوٰةَ لِذِكْرِىٓ", surah: "طه", ayah: 14 },
    { text: "وَٱلَّذِينَ جَٰهَدُوا۟ فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا ۚ وَإِنَّ ٱللَّهَ لَمَعَ ٱلْمُحْسِنِينَ", surah: "العنكبوت", ayah: 69 },
    { text: "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ ۚ وَٱللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ", surah: "الحديد", ayah: 4 },
    { text: "قُلْ يَٰعِبَادِ ٱلَّذِينَ ءَامَنُوا۟ ٱتَّقُوا۟ رَبَّكُمْ ۚ لِلَّذِينَ أَحْسَنُوا۟ فِى هَٰذِهِ ٱلدُّنْيَا حَسَنَةٌ ۗ وَأَرْضُ ٱللَّهِ وَٰسِعَةٌ ۗ إِنَّمَا يُوَفَّى ٱلصَّٰبِرُونَ أَجْرَهُم بِغَيْرِ حِسَابٍ", surah: "الزمر", ayah: 10 },
    { text: "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱسْتَعِينُوا۟ بِٱلصَّبْرِ وَٱلصَّلَوٰةِ ۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ", surah: "البقرة", ayah: 153 },
    { text: "قُلْ يَٰعِبَادِىَ ٱلَّذِينَ أَسْرَفُوا۟ عَلَىٰٓ أَنفُسِهِمْ لَا تَقْنَطُوا۟ مِن رَّحْمَةِ ٱللَّهِ ۚ إِنَّ ٱللَّهَ يَغْفِرُ ٱلذُّنُوبَ جَمِيعًا ۚ إِنَّهُۥ هُوَ ٱلْغَفُورُ ٱلرَّحِيمُ", surah: "الزمر", ayah: 53 },
    { text: "لِيُنفِقْ ذُو سَعَةٍ مِّن سَعَتِهِۦ ۖ وَمَن قُدِرَ عَلَيْهِ رِزْقُهُۥ فَلْيُنفِقْ مِمَّآ ءَاتَىٰهُ ٱللَّهُ ۚ لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا مَآ ءَاتَىٰهَا ۚ سَيَجْعَلُ ٱللَّهُ بَعْدَ عُسْرٍ يُسْرًا", surah: "الطلاق", ayah: 7 },
    { text: "ٱلَّذِينَ ءَامَنُوا۟ وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ ٱللَّهِ ۗ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ", surah: "الرعد", ayah: 28 },
    { text: "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", surah: "الشرح", ayah: 5 },
    { text: "أَلَآ إِنَّ أَوْلِيَآءَ ٱللَّهِ لَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ يَحْزَنُونَ", surah: "يونس", ayah: 62 },
    { text: "كَلَّا لَا تُطِعْهُ وَٱسْجُدْ وَٱقْتَرِب", surah: "العلق", ayah: 19 },
    { text: "يَٰٓأَيَّتُهَا ٱلنَّفْسُ ٱلْمُطْمَئِنَّةُ ۝ ٱرْجِعِىٓ إِلَىٰ رَبِّكِ رَاضِيَةً مَّرْضِيَّةً ۝ فَٱدْخُلِى فِى عِبَٰدِى ۝ وَٱدْخُلِى جَنَّتِى", surah: "الفجر", ayah: 27 },
  ] },
  { category: "التعليم والأحكام العملية", glyph: "book-open-check", weight: 10, verses: [
    { text: "فَتَعَٰلَى ٱللَّهُ ٱلْمَلِكُ ٱلْحَقُّ ۗ وَلَا تَعْجَلْ بِٱلْقُرْءَانِ مِن قَبْلِ أَن يُقْضَىٰٓ إِلَيْكَ وَحْيُهُۥ ۖ وَقُل رَّبِّ زِدْنِى عِلْمًا", surah: "طه", ayah: 114 },
    { text: "أَمَّنْ هُوَ قَٰنِتٌ ءَانَآءَ ٱلَّيْلِ سَاجِدًا وَقَآئِمًا يَحْذَرُ ٱلْءَاخِرَةَ وَيَرْجُوا۟ رَحْمَةَ رَبِّهِۦ ۗ قُلْ هَلْ يَسْتَوِى ٱلَّذِينَ يَعْلَمُونَ وَٱلَّذِينَ لَا يَعْلَمُونَ ۗ إِنَّمَا يَتَذَكَّرُ أُو۟لُوا۟ ٱلْأَلْبَٰبِ", surah: "الزمر", ayah: 9 },
    { text: "يُؤْتِى ٱلْحِكْمَةَ مَن يَشَآءُ ۚ وَمَن يُؤْتَ ٱلْحِكْمَةَ فَقَدْ أُوتِىَ خَيْرًا كَثِيرًا ۗ وَمَا يَذَّكَّرُ إِلَّآ أُو۟لُوا۟ ٱلْأَلْبَٰبِ", surah: "البقرة", ayah: 269 },
    { text: "ٱدْعُ إِلَىٰ سَبِيلِ رَبِّكَ بِٱلْحِكْمَةِ وَٱلْمَوْعِظَةِ ٱلْحَسَنَةِ ۖ وَجَٰدِلْهُم بِٱلَّتِى هِىَ أَحْسَنُ ۚ إِنَّ رَبَّكَ هُوَ أَعْلَمُ بِمَن ضَلَّ عَن سَبِيلِهِۦ ۖ وَهُوَ أَعْلَمُ بِٱلْمُهْتَدِينَ", surah: "النحل", ayah: 125 },
    { text: "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوٓا۟ إِذَا قِيلَ لَكُمْ تَفَسَّحُوا۟ فِى ٱلْمَجَٰلِسِ فَٱفْسَحُوا۟ يَفْسَحِ ٱللَّهُ لَكُمْ ۖ وَإِذَا قِيلَ ٱنشُزُوا۟ فَٱنشُزُوا۟ يَرْفَعِ ٱللَّهُ ٱلَّذِينَ ءَامَنُوا۟ مِنكُمْ وَٱلَّذِينَ أُوتُوا۟ ٱلْعِلْمَ دَرَجَٰتٍ ۚ وَٱللَّهُ بِمَا تَعْمَلُونَ خَبِيرٌ", surah: "المجادلة", ayah: 11 },
    { text: "وَمَآ أَرْسَلْنَا مِن قَبْلِكَ إِلَّا رِجَالًا نُّوحِىٓ إِلَيْهِمْ ۚ فَسْـَٔلُوٓا۟ أَهْلَ ٱلذِّكْرِ إِن كُنتُمْ لَا تَعْلَمُونَ", surah: "النحل", ayah: 43 },
    { text: "إِنَّ ٱللَّهَ يَأْمُرُ بِٱلْعَدْلِ وَٱلْإِحْسَٰنِ وَإِيتَآئِ ذِى ٱلْقُرْبَىٰ وَيَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ وَٱلْبَغْىِ ۚ يَعِظُكُمْ لَعَلَّكُمْ تَذَكَّرُونَ", surah: "النحل", ayah: 90 },
    { text: "وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوٓا۟ إِلَّآ إِيَّاهُ وَبِٱلْوَٰلِدَيْنِ إِحْسَٰنًا ۚ إِمَّا يَبْلُغَنَّ عِندَكَ ٱلْكِبَرَ أَحَدُهُمَآ أَوْ كِلَاهُمَا فَلَا تَقُل لَّهُمَآ أُفٍّ وَلَا تَنْهَرْهُمَا وَقُل لَّهُمَا قَوْلًا كَرِيمًا", surah: "الإسراء", ayah: 23 },
    { text: "وَلَا تَقْفُ مَا لَيْسَ لَكَ بِهِۦ عِلْمٌ ۚ إِنَّ ٱلسَّمْعَ وَٱلْبَصَرَ وَٱلْفُؤَادَ كُلُّ أُو۟لَٰٓئِكَ كَانَ عَنْهُ مَسْـُٔولًا", surah: "الإسراء", ayah: 36 },
    { text: "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوٓا۟ إِن جَآءَكُمْ فَاسِقٌۢ بِنَبَإٍ فَتَبَيَّنُوٓا۟ أَن تُصِيبُوا۟ قَوْمًۢا بِجَهَٰلَةٍ فَتُصْبِحُوا۟ عَلَىٰ مَا فَعَلْتُمْ نَٰدِمِينَ", surah: "الحجرات", ayah: 6 },
    { text: "إِنَّ ٱللَّهَ يَأْمُرُكُمْ أَن تُؤَدُّوا۟ ٱلْأَمَٰنَٰتِ إِلَىٰٓ أَهْلِهَا وَإِذَا حَكَمْتُم بَيْنَ ٱلنَّاسِ أَن تَحْكُمُوا۟ بِٱلْعَدْلِ", surah: "النساء", ayah: 58 },
    { text: "كُونُوا۟ قَوَّٰمِينَ بِٱلْقِسْطِ شُهَدَآءَ لِلَّهِ وَلَوْ عَلَىٰٓ أَنفُسِكُمْ أَوِ ٱلْوَٰلِدَيْنِ وَٱلْأَقْرَبِينَ", surah: "النساء", ayah: 135 },
    { text: "كُونُوا۟ قَوَّٰمِينَ لِلَّهِ شُهَدَآءَ بِٱلْقِسْطِ ۖ وَلَا يَجْرِمَنَّكُمْ شَنَـَٔانُ قَوْمٍ عَلَىٰٓ أَلَّا تَعْدِلُوا۟ ۚ ٱعْدِلُوا۟ هُوَ أَقْرَبُ لِلتَّقْوَىٰ", surah: "المائدة", ayah: 8 },
    { text: "لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا ٱكْتَسَبَتْ", surah: "البقرة", ayah: 286 },
    { text: "لَن تَنَالُوا۟ ٱلْبِرَّ حَتَّىٰ تُنفِقُوا۟ مِمَّا تُحِبُّونَ ۚ وَمَا تُنفِقُوا۟ مِن شَىْءٍ فَإِنَّ ٱللَّهَ بِهِۦ عَلِيمٌ", surah: "آل عمران", ayah: 92 },
    { text: "وَأَنفِقُوا۟ فِى سَبِيلِ ٱللَّهِ وَلَا تُلْقُوا۟ بِأَيْدِيكُمْ إِلَى ٱلتَّهْلُكَةِ ۛ وَأَحْسِنُوٓا۟ ۛ إِنَّ ٱللَّهَ يُحِبُّ ٱلْمُحْسِنِينَ", surah: "البقرة", ayah: 195 },
  ] }
];

const thematicPassages = [
  { category: "الحق والإيمان بالله", glyph: "scale", weight: 36, ranges: [[2,1,5],[2,152,157],[2,164,167],[2,177,177],[2,183,187],[2,201,202],[2,255,257],[2,261,274],[2,284,286],[3,102,110],[3,133,139],[3,190,200],[4,36,40],[4,58,59],[4,135,136],[5,8,10],[5,32,32],[5,48,48],[5,90,100],[6,151,153],[6,160,165],[9,119,120],[10,57,64]] },
  { category: "الحكمة والعدل والأخلاق", glyph: "scale-3d", weight: 28, ranges: [[13,19,29],[14,24,27],[14,35,41],[16,90,97],[16,125,128],[17,23,39],[17,70,70]] },
  { category: "التزكية والعمل الصالح", glyph: "sprout", weight: 24, ranges: [[23,1,11],[23,57,61],[24,21,22],[24,27,31],[24,35,35],[24,58,61],[25,63,77],[29,2,3],[29,45,45],[29,69,69],[30,20,30],[30,41,42],[30,54,60],[31,12,19],[31,20,34],[33,35,35],[33,70,71],[35,15,18],[35,27,29],[35,32,32]] },
  { category: "القرب والرحمة والتفكر", glyph: "heart-handshake", weight: 32, ranges: [[39,9,10],[39,17,18],[39,22,23],[39,53,55],[39,62,67],[40,60,65],[41,30,36],[42,13,13],[42,15,15],[42,36,43],[46,13,16],[51,20,23],[51,55,58],[53,32,32],[53,39,41],[55,1,13],[55,26,30],[57,3,4],[57,20,20],[57,25,25],[57,28,28],[59,18,24],[60,8,9],[61,2,4],[61,10,13],[62,9,11],[64,11,18],[67,2,5],[67,15,15],[73,8,9],[73,20,20],[76,8,12],[76,22,23],[103,1,3]] },
];

let activeVerseGroups = verseGroups;
let verseLoadPromise = null;
let cachedHomeVerse = null;
const verseCacheKey = "wird:thematic-verses:v1";

function referencesForPassage([surah, first, last]) {
  return Array.from({ length: last - first + 1 }, (_, index) => `${surah}:${first + index}`);
}

export function expectedThematicVerseCount() {
  return thematicPassages.reduce((count, group) => count + group.ranges.reduce((sum, range) => sum + range[2] - range[1] + 1, 0), 0);
}

export function buildThematicVerseGroups(quranData) {
  const surahs = quranData?.data?.surahs || quranData?.surahs || [];
  const lookup = new Map();
  for (const surah of surahs) {
    for (const ayah of surah.ayahs || []) lookup.set(`${surah.number}:${ayah.numberInSurah || ayah.number}`, ayah.text);
  }
  const groups = thematicPassages.map(group => ({
    category: group.category,
    glyph: group.glyph,
    weight: group.weight,
    verses: group.ranges.flatMap(range => referencesForPassage(range).map(reference => {
      const [surahNumber, ayah] = reference.split(":").map(Number);
      const text = lookup.get(reference);
      if (!text) return null;
      const surah = surahs[surahNumber - 1];
      return { text, surah: surah?.name || String(surahNumber), surahNumber, ayah };
    }).filter(Boolean)),
  }));
  return groups;
}

export async function loadThematicVerses() {
  if (verseLoadPromise) return verseLoadPromise;
  verseLoadPromise = (async () => {
    try {
      const cached = JSON.parse(localStorage.getItem(verseCacheKey) || "null");
      if (Array.isArray(cached) && cached.reduce((sum, group) => sum + group.verses.length, 0) >= 300) {
        activeVerseGroups = cached;
        cachedHomeVerse = null;
        return activeVerseGroups;
      }
    } catch {}
    try {
      const response = await fetch("https://api.alquran.cloud/v1/quran/quran-uthmani", { cache: "force-cache" });
      if (!response.ok) return activeVerseGroups;
      const payload = await response.json();
      const groups = buildThematicVerseGroups(payload);
      const count = groups.reduce((sum, group) => sum + group.verses.length, 0);
      if (count < 300) return activeVerseGroups;
      activeVerseGroups = groups;
      cachedHomeVerse = null;
      try { localStorage.setItem(verseCacheKey, JSON.stringify(groups)); } catch {}
    } catch {}
    return activeVerseGroups;
  })();
  return verseLoadPromise;
}

export function getThematicVerse(reference) {
  return activeVerseGroups.flatMap(group => group.verses.map(verse => ({ ...verse, category: group.category })))
    .find(verse => `${verse.surah}:${verse.ayah}` === reference) || null;
}

function pickVerse() {
  const dayKey = today();
  if (cachedHomeVerse?.day === dayKey) return cachedHomeVerse.verse;
  const totalWeight = activeVerseGroups.reduce((total, group) => total + group.weight, 0);
  let draw = Math.random() * totalWeight;
  const group = activeVerseGroups.find(item => (draw -= item.weight) < 0) || activeVerseGroups[0];
  const previousKey = (() => { try { return sessionStorage.getItem("wird:last-home-verse"); } catch { return ""; } })();
  let candidates = group.verses.filter(verse => `${verse.surah}:${verse.ayah}` !== previousKey);
  if (!candidates.length) candidates = group.verses;
  const verse = candidates[Math.floor(Math.random() * candidates.length)];
  try { sessionStorage.setItem("wird:last-home-verse", `${verse.surah}:${verse.ayah}`); } catch {}
  const result = { ...verse, category: group.category };
  cachedHomeVerse = { day: dayKey, verse: result };
  return result;
}

export function nextHomeVerse() {
  const currentVerse = cachedHomeVerse?.verse || pickVerse();
  const currentReference = `${currentVerse.surah}:${currentVerse.ayah}`;
  try { sessionStorage.setItem("wird:last-home-verse", currentReference); } catch {}
  cachedHomeVerse = null;
  const nextVerse = pickVerse();
  if (`${nextVerse.surah}:${nextVerse.ayah}` !== currentReference) return nextVerse;

  const alternatives = activeVerseGroups.flatMap(group => group.verses
    .filter(verse => `${verse.surah}:${verse.ayah}` !== currentReference)
    .map(verse => ({ ...verse, category: group.category })));
  if (!alternatives.length) return nextVerse;
  const verse = alternatives[Math.floor(Math.random() * alternatives.length)];
  cachedHomeVerse = { day: today(), verse };
  try { sessionStorage.setItem("wird:last-home-verse", `${verse.surah}:${verse.ayah}`); } catch {}
  return verse;
}

export function homeShortcuts(state) {
  const preferences = state["settings/preferences"] || {};
  const available = sections.filter(([id]) => !["home", "settings"].includes(id));
  const defaults = ["daily-plan", "dua", "quran-favorites", "reflections", "private-worship", "calendar", "ideas"];
  const selected = Array.isArray(preferences.homeSections) ? preferences.homeSections : defaults;
  const visible = available.filter(([id]) => selected.includes(id));
  const records = state["usage/records"]?.days || {};
  const metrics = {};

  for (const day of Object.values(records)) {
    for (const [route, count] of Object.entries(day.routeVisits || {})) {
      metrics[route] ??= { visits: 0, seconds: 0 };
      metrics[route].visits += Number(count) || 0;
    }
    for (const [route, seconds] of Object.entries(day.routeSeconds || {})) {
      metrics[route] ??= { visits: 0, seconds: 0 };
      metrics[route].seconds += Number(seconds) || 0;
    }
  }

  const priority = ["daily-plan", "dua", "dhikr", "challenges", "reflections", "private-worship", "calendar", "ideas", "shares", "hadiths", "achievements", "usage", "profile"];
  const originalOrder = new Map(available.map(([id], index) => [id, index]));
  if (preferences.homeSort === "manual") {
    const manualOrder = Array.isArray(preferences.homeOrder) ? preferences.homeOrder : [];
    visible.sort((a, b) => {
      const aIndex = manualOrder.indexOf(a[0]);
      const bIndex = manualOrder.indexOf(b[0]);
      return (aIndex < 0 ? Number.MAX_SAFE_INTEGER : aIndex) - (bIndex < 0 ? Number.MAX_SAFE_INTEGER : bIndex) || originalOrder.get(a[0]) - originalOrder.get(b[0]);
    });
  } else if (preferences.homeSort === "frequent") {
    visible.sort((a, b) => (metrics[b[0]]?.visits || 0) - (metrics[a[0]]?.visits || 0) || originalOrder.get(a[0]) - originalOrder.get(b[0]));
  } else if (preferences.homeSort !== "priority") {
    visible.sort((a, b) => {
      const score = id => (metrics[id]?.seconds || 0) + (metrics[id]?.visits || 0) * 20;
      return score(b[0]) - score(a[0]) || originalOrder.get(a[0]) - originalOrder.get(b[0]);
    });
  } else {
    visible.sort((a, b) => priority.indexOf(a[0]) - priority.indexOf(b[0]));
  }
  return visible;
}

export function render({ state }) {
  const counters = state["dhikr/counters"] || [];
  const challenges = state["challenges/active"] || [];
  const done = challenges.filter(item => (item.dates || []).includes(today())).length;
  const totalDhikr = Number(state["dhikr/archivedTotal"] || 0) || counters.reduce((sum, item) => sum + (Number(item.total) || 0), 0);
  const verse = pickVerse();
  const favoriteReferences = new Set((state["quran/favorites"] || []).map(item => item.id));
  const featuredReference = `${verse.surah}:${verse.ayah}`;
  const featuredFavorite = favoriteReferences.has(featuredReference);
  const hijri = new Intl.DateTimeFormat("ar-SA-u-ca-islamic-umalqura", { day: "numeric", month: "long" }).format(new Date());

  return `<section class="home-hero glass-panel"><img class="home-hero-image" src="/static/shah-mosque.jpg" alt="زخارف مسجد الشاه في أصفهان"><div class="hero-kicker">${icon("sun-medium", 16)} ${esc(hijri)}</div><div class="verse-theme">${icon("book-open-check", 15)} <span data-home-verse-category>${esc(verse.category)}</span></div><h2 class="home-verse">${esc(verse.text)}</h2><div class="verse-reference"><span data-home-verse-reference="${esc(featuredReference)}">سورة ${esc(verse.surah)} · الآية ${number(verse.ayah)}</span><button class="verse-next-button" type="button" data-action="next-home-verse" aria-label="تبديل آية اليوم" title="تبديل آية اليوم">${icon("refresh-cw", 16)}</button><button class="verse-favorite-button verse-favorite-button--hero ${featuredFavorite ? "is-favorite" : ""}" type="button" data-action="toggle-verse-favorite" data-id="${esc(featuredReference)}" aria-label="${featuredFavorite ? "إزالة الآية من المفضلة" : "إضافة الآية إلى المفضلة"}" aria-pressed="${featuredFavorite}" title="${featuredFavorite ? "إزالة من المفضلة" : "إضافة إلى المفضلة"}">${icon("heart", 16)}</button></div><div class="hero-rule"><span></span><i>۞</i><span></span></div><a class="home-image-credit" href="https://commons.wikimedia.org/wiki/File:Shah_Mosque_(Isfahan).jpg" target="_blank" rel="noopener noreferrer">Amir Pashaei · CC BY-SA 4.0</a></section>
  <details class="verse-library glass-panel"><summary>${icon("library", 17)} آيات القرآن حسب الموضوع <small>${number(activeVerseGroups.reduce((total, group) => total + group.verses.length, 0))} آية</small></summary><div class="verse-groups">${activeVerseGroups.map(group => `<section class="verse-group"><h3>${icon(group.glyph, 16)} ${esc(group.category)}<small>${number(group.verses.length)} آية</small></h3><div class="verse-group-list">${group.verses.map(item => { const reference = `${item.surah}:${item.ayah}`; const isFavorite = favoriteReferences.has(reference); return `<article class="verse-list-item"><button class="verse-favorite-button ${isFavorite ? "is-favorite" : ""}" type="button" data-action="toggle-verse-favorite" data-id="${esc(reference)}" aria-label="${isFavorite ? "إزالة من الآيات المفضلة" : "إضافة إلى الآيات المفضلة"}" aria-pressed="${isFavorite}">${icon("heart", 16)}</button><p>${esc(item.text)}</p><small>سورة ${esc(item.surah)} · الآية ${number(item.ayah)}</small></article>`; }).join("")}</div></section>`).join("")}</div></details>
  <div class="home-stats"><button class="home-stat glass-panel" data-route="dhikr"><span>${icon("circle-dot")}</span><strong>${number(totalDhikr)}</strong><small>ذكر محفوظ</small></button><button class="home-stat glass-panel" data-route="challenges"><span>${icon("check-check")}</span><strong>${number(done)}</strong><small>إنجازات اليوم</small></button></div>
  <div class="home-heading"><h2>مساحتك</h2><button type="button" class="plain-action" data-action="open-sections">كل الأقسام ${icon("arrow-left", 15)}</button></div>
  <div class="home-links">${homeShortcuts(state).map(([id, label, glyph]) => `<button type="button" class="home-link glass-panel" data-route="${id}">${icon(glyph, 20)}<span>${esc(label)}</span>${icon("chevron-left", 15)}</button>`).join("")}</div>`;
}
