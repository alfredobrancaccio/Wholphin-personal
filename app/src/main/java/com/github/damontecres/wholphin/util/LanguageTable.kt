package com.github.damontecres.wholphin.util

/**
 * Wholphin-Personal: the languages of ISO 639-1, so that recognising them does not depend on the
 * tables of the Android version. One for each line: two letters, three letters, name in English, in
 * Italian & in the language itself (empty if as in English). Made from the data of the JDK
 */
internal val LANGUAGE_TABLE =
    """
    aa|aar|Afar|afar|
    ab|abk|Abkhazian|abcaso|
    ae|ave|Avestan|avestan|
    af|afr|Afrikaans|afrikaans|
    ak|aka|Akan|akan|
    am|amh|Amharic|amarico|አማርኛ
    an|arg|Aragonese|aragonese|
    ar|ara|Arabic|arabo|العربية
    as|asm|Assamese|assamese|অসমীয়া
    av|ava|Avaric|avaro|
    ay|aym|Aymara|aymara|
    az|aze|Azerbaijani|azerbaigiano|azərbaycan
    ba|bak|Bashkir|baschiro|
    be|bel|Belarusian|bielorusso|беларуская
    bg|bul|Bulgarian|bulgaro|български
    bh|bih|Bihari|bihari|
    bi|bis|Bislama|bislama|
    bm|bam|Bambara|bambara|bamanakan
    bn|ben|Bangla|bengalese|বাংলা
    bo|bod|Tibetan|tibetano|བོད་སྐད་
    br|bre|Breton|bretone|brezhoneg
    bs|bos|Bosnian|bosniaco|bosanski
    ca|cat|Catalan|catalano|català
    ce|che|Chechen|ceceno|нохчийн
    ch|cha|Chamorro|chamorro|
    co|cos|Corsican|corso|
    cr|cre|Cree|cree|
    cs|ces|Czech|ceco|čeština
    cu|chu|Church Slavic|slavo ecclesiastico|
    cv|chv|Chuvash|ciuvascio|чӑваш
    cy|cym|Welsh|gallese|Cymraeg
    da|dan|Danish|danese|dansk
    de|deu|German|tedesco|Deutsch
    dv|div|Divehi|divehi|
    dz|dzo|Dzongkha|dzongkha|རྫོང་ཁ
    ee|ewe|Ewe|ewe|Eʋegbe
    el|ell|Greek|greco|Ελληνικά
    en|eng|English|inglese|
    eo|epo|Esperanto|esperanto|esperanto
    es|spa|Spanish|spagnolo|español
    et|est|Estonian|estone|eesti
    eu|eus|Basque|basco|euskara
    fa|fas|Persian|persiano|فارسی
    ff|ful|Fula|fulah|Pulaar
    fi|fin|Finnish|finlandese|suomi
    fj|fij|Fijian|figiano|
    fo|fao|Faroese|faroese|føroyskt
    fr|fra|French|francese|français
    fy|fry|Western Frisian|frisone occidentale|Frysk
    ga|gle|Irish|irlandese|Gaeilge
    gd|gla|Scottish Gaelic|gaelico scozzese|Gàidhlig
    gl|glg|Galician|galiziano|galego
    gn|grn|Guarani|guaraní|
    gu|guj|Gujarati|gujarati|ગુજરાતી
    gv|glv|Manx|mannese|Gaelg
    ha|hau|Hausa|hausa|
    he|heb|Hebrew|ebraico|עברית
    hi|hin|Hindi|hindi|हिन्दी
    ho|hmo|Hiri Motu|hiri motu|
    hr|hrv|Croatian|croato|hrvatski
    ht|hat|Haitian Creole|creolo haitiano|créole haïtien
    hu|hun|Hungarian|ungherese|magyar
    hy|hye|Armenian|armeno|հայերեն
    hz|her|Herero|herero|
    ia|ina|Interlingua|interlingua|interlingua
    id|ind|Indonesian|indonesiano|Indonesia
    ie|ile|Interlingue|interlingue|
    ig|ibo|Igbo|igbo|
    ii|iii|Sichuan Yi|sichuan yi|ꆈꌠꉙ
    ik|ipk|Inupiaq|inupiak|
    io|ido|Ido|ido|
    is|isl|Icelandic|islandese|íslenska
    it|ita|Italian|italiano|italiano
    iu|iku|Inuktitut|inuktitut|
    ja|jpn|Japanese|giapponese|日本語
    jv|jav|Javanese|giavanese|Jawa
    ka|kat|Georgian|georgiano|ქართული
    kg|kon|Kongo|kongo|
    ki|kik|Kikuyu|kikuyu|Gikuyu
    kj|kua|Kuanyama|kuanyama|
    kk|kaz|Kazakh|kazako|қазақ тілі
    kl|kal|Kalaallisut|groenlandese|kalaallisut
    km|khm|Khmer|khmer|ខ្មែរ
    kn|kan|Kannada|kannada|ಕನ್ನಡ
    ko|kor|Korean|coreano|한국어
    kr|kau|Kanuri|kanuri|
    ks|kas|Kashmiri|kashmiri|کٲشُر
    ku|kur|Kurdish|curdo|kurdî
    kv|kom|Komi|komi|
    kw|cor|Cornish|cornico|kernewek
    ky|kir|Kyrgyz|kirghiso|кыргызча
    la|lat|Latin|latino|
    lb|ltz|Luxembourgish|lussemburghese|Lëtzebuergesch
    lg|lug|Ganda|ganda|Luganda
    li|lim|Limburgish|limburghese|
    ln|lin|Lingala|lingala|lingála
    lo|lao|Lao|lao|ລາວ
    lt|lit|Lithuanian|lituano|lietuvių
    lu|lub|Luba-Katanga|luba-katanga|Tshiluba
    lv|lav|Latvian|lettone|latviešu
    mg|mlg|Malagasy|malgascio|
    mh|mah|Marshallese|marshallese|
    mi|mri|Māori|maori|
    mk|mkd|Macedonian|macedone|македонски
    ml|mal|Malayalam|malayalam|മലയാളം
    mn|mon|Mongolian|mongolo|монгол
    mo|mol|Moldavian|moldavo|
    mr|mar|Marathi|marathi|मराठी
    ms|msa|Malay|malese|Melayu
    mt|mlt|Maltese|maltese|Malti
    my|mya|Burmese|birmano|မြန်မာ
    na|nau|Nauru|nauru|
    nb|nob|Norwegian Bokmål|norvegese bokmål|norsk bokmål
    nd|nde|North Ndebele|ndebele del nord|isiNdebele
    ne|nep|Nepali|nepalese|नेपाली
    ng|ndo|Ndonga|ndonga|
    nl|nld|Dutch|olandese|Nederlands
    nn|nno|Norwegian Nynorsk|norvegese nynorsk|norsk nynorsk
    no|nor|Norwegian|norvegese|norsk
    nr|nbl|South Ndebele|ndebele del sud|
    nv|nav|Navajo|navajo|
    ny|nya|Nyanja|nyanja|
    oc|oci|Occitan|occitano|
    oj|oji|Ojibwa|ojibwa|
    om|orm|Oromo|oromo|Oromoo
    or|ori|Odia|odia|ଓଡ଼ିଆ
    os|oss|Ossetic|ossetico|ирон
    pa|pan|Punjabi|punjabi|ਪੰਜਾਬੀ
    pi|pli|Pali|pali|
    pl|pol|Polish|polacco|polski
    ps|pus|Pashto|pashto|پښتو
    pt|por|Portuguese|portoghese|português
    qu|que|Quechua|quechua|Runasimi
    rm|roh|Romansh|romancio|rumantsch
    rn|run|Rundi|rundi|Ikirundi
    ro|ron|Romanian|rumeno|română
    ru|rus|Russian|russo|русский
    rw|kin|Kinyarwanda|kinyarwanda|
    sa|san|Sanskrit|sanscrito|संस्कृत भाषा
    sc|srd|Sardinian|sardo|sardu
    sd|snd|Sindhi|sindhi|سنڌي
    se|sme|Northern Sami|sami del nord|davvisámegiella
    sg|sag|Sango|sango|Sängö
    si|sin|Sinhala|singalese|සිංහල
    sk|slk|Slovak|slovacco|slovenčina
    sl|slv|Slovenian|sloveno|slovenščina
    sm|smo|Samoan|samoano|
    sn|sna|Shona|shona|chiShona
    so|som|Somali|somalo|Soomaali
    sq|sqi|Albanian|albanese|shqip
    sr|srp|Serbian|serbo|српски
    ss|ssw|Swati|swati|
    st|sot|Southern Sotho|sotho del sud|
    su|sun|Sundanese|sundanese|Basa Sunda
    sv|swe|Swedish|svedese|svenska
    sw|swa|Swahili|swahili|Kiswahili
    ta|tam|Tamil|tamil|தமிழ்
    te|tel|Telugu|telugu|తెలుగు
    tg|tgk|Tajik|tagico|тоҷикӣ
    th|tha|Thai|thailandese|ไทย
    ti|tir|Tigrinya|tigrino|ትግርኛ
    tk|tuk|Turkmen|turcomanno|türkmen dili
    tl|tgl|Tagalog|tagalog|
    tn|tsn|Tswana|tswana|
    to|ton|Tongan|tongano|lea fakatonga
    tr|tur|Turkish|turco|Türkçe
    ts|tso|Tsonga|tsonga|
    tt|tat|Tatar|tataro|татар
    tw|twi|Twi|ci|
    ty|tah|Tahitian|taitiano|
    ug|uig|Uyghur|uiguro|ئۇيغۇرچە
    uk|ukr|Ukrainian|ucraino|українська
    ur|urd|Urdu|urdu|اردو
    uz|uzb|Uzbek|uzbeco|o‘zbek
    ve|ven|Venda|venda|
    vi|vie|Vietnamese|vietnamita|Tiếng Việt
    vo|vol|Volapük|volapük|
    wa|wln|Walloon|vallone|
    wo|wol|Wolof|wolof|
    xh|xho|Xhosa|xhosa|IsiXhosa
    yi|yid|Yiddish|yiddish|ייִדיש
    yo|yor|Yoruba|yoruba|Èdè Yorùbá
    za|zha|Zhuang|zhuang|
    zh|zho|Chinese|cinese|中文
    zu|zul|Zulu|zulu|isiZulu
    """.trimIndent()
