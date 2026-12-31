package com.example.domain.glossary

enum class GlossaryCategory(val label: String) {
  ALL("Semua"),
  BASIC("Dasar & Pasar"),
  IDX("Mekanisme BEI"),
  TECHNICAL("Teknikal"),
  BANDAR("Volume & Bandar"),
  FUNDAMENTAL("Fundamental"),
  ACTION("Aksi Korporasi"),
  SYARIAH("Syariah"),
  RISK("Risiko & Psikologi")
}

data class GlossaryTerm(
  val id: String,
  val term: String,
  val shortCode: String? = null,
  val category: GlossaryCategory,
  val definition: String,
  val example: String,
  val formula: String? = null
)

object StockGlossaryRepository {
  val allTerms: List<GlossaryTerm> = listOf(
    // --- DASAR & PASAR ---
    GlossaryTerm(
      id = "ihsg",
      term = "Indeks Harga Saham Gabungan",
      shortCode = "IHSG",
      category = GlossaryCategory.BASIC,
      definition = "Indeks utama yang mengukur kinerja rata-rata tertimbang seluruh saham yang tercatat di Bursa Efek Indonesia (BEI).",
      example = "Jika IHSG naik +1,2%, sentimen pasar Indonesia secara umum sedang positif sehingga peluang swing ikut membaik."
    ),
    GlossaryTerm(
      id = "emiten",
      term = "Emiten",
      category = GlossaryCategory.BASIC,
      definition = "Perusahaan (baik swasta maupun BUMN) yang menerbitkan dan memperjualbelikan sahamnya kepada publik di bursa.",
      example = "Setiap emiten di BEI memiliki kode saham unik 4 huruf."
    ),
    GlossaryTerm(
      id = "lot",
      term = "Lot",
      category = GlossaryCategory.BASIC,
      definition = "Satuan standar minimum pembelian dan penjualan saham di BEI. Sejak 2014, 1 lot sama dengan 100 lembar saham.",
      example = "Jika harga saham Rp 1.000/lembar, modal minimal membeli 1 lot adalah Rp 100.000 (belum termasuk fee broker)."
    ),
    GlossaryTerm(
      id = "bid_offer",
      term = "Bid & Offer (Ask)",
      category = GlossaryCategory.BASIC,
      definition = "Bid adalah antrean harga beli terbaik dari pembeli, sedangkan Offer/Ask adalah antrean harga jual terbaik dari penjual.",
      example = "Jika Bid Rp 995 dan Offer Rp 1.000, pembeli yang ingin langsung dapat barang harus mengambil di harga Offer Rp 1.000."
    ),
    GlossaryTerm(
      id = "spread",
      term = "Spread",
      category = GlossaryCategory.BASIC,
      definition = "Selisih antara harga Offer terendah dengan harga Bid tertinggi. Semakin tipis spread, semakin likuid saham tersebut.",
      example = "Saham ber-spread 1 tick jauh lebih aman untuk daytrade daripada saham yang loncat-loncat 5–10 tick."
    ),
    GlossaryTerm(
      id = "capital_gain_loss",
      term = "Capital Gain & Capital Loss",
      category = GlossaryCategory.BASIC,
      definition = "Capital Gain adalah keuntungan dari selisih harga jual lebih tinggi dari harga beli. Capital Loss adalah kerugian saat harga jual lebih rendah.",
      example = "Beli 10 lot di Rp 1.000 lalu jual di Rp 1.150 menghasilkan capital gain kotor Rp 150.000 (+15%)."
    ),
    GlossaryTerm(
      id = "dividen",
      term = "Dividen",
      category = GlossaryCategory.BASIC,
      definition = "Sebagian laba bersih perusahaan yang dibagikan kepada pemegang saham (tunai maupun saham baru) setelah disetujui RUPS.",
      example = "Emiten membagikan dividen tunai Rp 100/lembar, maka pemilik 20 lot (2.000 lembar) menerima Rp 200.000 sebelum pajak."
    ),
    GlossaryTerm(
      id = "blue_chip",
      term = "Blue Chip (First Liner)",
      category = GlossaryCategory.BASIC,
      definition = "Saham perusahaan besar, mapan, berfundamental kuat, berlikuiditas sangat tinggi, dan relatif stabil pergerakannya.",
      example = "Cocok untuk swing terukur maupun investasi jangka panjang dengan risiko likuiditas minimal."
    ),
    GlossaryTerm(
      id = "second_third_liner",
      term = "Second Liner & Third Liner",
      category = GlossaryCategory.BASIC,
      definition = "Second liner adalah saham berkapitalisasi menengah (cukup aktif & fluktuatif). Third liner adalah saham kecil berisiko tinggi dan mudah digerakkan.",
      example = "Volatilitas third liner tinggi — bisa naik cepat, namun juga rawan ARA/ARB beruntun."
    ),
    GlossaryTerm(
      id = "market_cap",
      term = "Kapitalisasi Pasar",
      shortCode = "Market Cap",
      category = GlossaryCategory.BASIC,
      definition = "Total nilai perusahaan berdasarkan harga pasar saham saat ini.",
      example = "Emiten dengan 10 miliar lembar saham di harga Rp 1.000 memiliki market cap Rp 10 triliun.",
      formula = "Market Cap = Harga Saham × Jumlah Saham Beredar"
    ),
    GlossaryTerm(
      id = "bullish_bearish",
      term = "Bullish, Bearish & Sideways",
      category = GlossaryCategory.BASIC,
      definition = "Bullish adalah kondisi harga tren naik, Bearish adalah tren turun, dan Sideways adalah harga bergerak mendatar di rentang tertentu.",
      example = "Strategi breakout cocok saat transisi dari sideways ke bullish."
    ),
    GlossaryTerm(
      id = "likuiditas",
      term = "Likuiditas",
      category = GlossaryCategory.BASIC,
      definition = "Kemudahan suatu saham dibeli atau dijual dalam jumlah besar tanpa mengubah harga pasarnya secara drastis.",
      example = "Utamakan saham dengan rata-rata nilai transaksi harian minimal miliaran rupiah agar mudah keluar saat cut loss."
    ),
    GlossaryTerm(
      id = "free_float",
      term = "Free Float",
      category = GlossaryCategory.BASIC,
      definition = "Persentase saham yang dimiliki publik dan aktif diperdagangkan di bursa (tidak termasuk pengendali atau pemegang saham terkunci).",
      example = "Free float terlalu kecil membuat harga sangat mudah melesat maupun anjlok karena barang langka."
    ),

    // --- MEKANISME BEI ---
    GlossaryTerm(
      id = "ara",
      term = "Auto Rejection Atas",
      shortCode = "ARA",
      category = GlossaryCategory.IDX,
      definition = "Batas kenaikan harga saham maksimum dalam satu hari perdagangan sesuai aturan fraksi/rentang harga BEI.",
      example = "Di rentang harga tertentu (Rp 200–5.000), batas ARA reguler adalah sekitar +25% dalam sehari."
    ),
    GlossaryTerm(
      id = "arb",
      term = "Auto Rejection Bawah",
      shortCode = "ARB",
      category = GlossaryCategory.IDX,
      definition = "Batas penurunan harga saham maksimum dalam satu hari perdagangan di BEI. Saat terkunci ARB, tidak ada antrean Bid tersisa.",
      example = "Selalu disiplin pasang Stop Loss sebelum harga mendekati ARB agar posisi tetap bisa terjual."
    ),
    GlossaryTerm(
      id = "fraksi_harga",
      term = "Fraksi Harga (Tick Size)",
      category = GlossaryCategory.IDX,
      definition = "Kelipatan perubahan harga saham resmi di BEI: Rp 1 (< Rp 200), Rp 2 (Rp 200–500), Rp 5 (Rp 500–2.000), Rp 10 (Rp 2.000–5.000), dan Rp 25 (> Rp 5.000).",
      example = "Saham di harga Rp 1.500 hanya boleh naik/turun kelipatan Rp 5, seperti Rp 1.505 atau Rp 1.495."
    ),
    GlossaryTerm(
      id = "suspensi",
      term = "Suspensi (Suspend)",
      category = GlossaryCategory.IDX,
      definition = "Penghentian sementara perdagangan suatu saham oleh BEI karena kenaikan/penurunan tak wajar, masalah keterbukaan informasi, atau kewajiban finansial.",
      example = "Emiten yang disuspensi tidak bisa dibeli maupun dijual sampai bursa mencabut suspensinya."
    ),
    GlossaryTerm(
      id = "uma",
      term = "Unusual Market Activity",
      shortCode = "UMA",
      category = GlossaryCategory.IDX,
      definition = "Pengumuman resmi BEI bahwa pergerakan harga atau volume suatu saham sedang di luar kebiasaan dibandingkan periode sebelumnya.",
      example = "Pengumuman UMA bukan berarti saham pasti jelek, tetapi sinyal peringatan untuk lebih waspada dan cek berita resmi."
    ),
    GlossaryTerm(
      id = "fca",
      term = "Full Call Auction (Papan Pemantauan Khusus)",
      shortCode = "FCA",
      category = GlossaryCategory.IDX,
      definition = "Mekanisme lelang berkala tertutup untuk saham yang masuk kriteria pemantauan khusus BEI (notasi khusus), sehingga order book tidak menampilkan antrean real-time biasa.",
      example = "Periksa notasi khusus sebelum trading harian karena likuiditas dan batas auto-rejection di papan FCA berbeda."
    ),
    GlossaryTerm(
      id = "pre_open_close",
      term = "Pre-Opening & Pre-Closing",
      category = GlossaryCategory.IDX,
      definition = "Sesi pembentukan harga pembukaan dan penutupan bursa melalui pencocokan seluruh antrean beli/jual pada satu harga keseimbangan (IEP).",
      example = "Banyak trader harian memantau lonjakan volume di sesi pre-closing untuk membaca minat akumulasi akhir hari."
    ),
    GlossaryTerm(
      id = "t_plus_2",
      term = "Settlement T+2",
      shortCode = "T+2",
      category = GlossaryCategory.IDX,
      definition = "Waktu penyelesaian transaksi saham di BEI, yaitu 2 hari bursa setelah tanggal transaksi (T).",
      example = "Jika menjual saham hari Senin, dana kas resmi selesai dan bisa ditarik ke rekening bank pada hari Rabu (bila tak libur)."
    ),
    GlossaryTerm(
      id = "iep_iev",
      term = "IEP & IEV",
      shortCode = "IEP/IEV",
      category = GlossaryCategory.IDX,
      definition = "Indicative Equilibrium Price (IEP) adalah estimasi harga cocok saat pre-opening/pre-closing/FCA, dan IEV adalah estimasi jumlah volume yang akan cocok.",
      example = "IEP jauh di atas harga penutupan sebelumnya disertai IEV besar menandakan tekanan beli tinggi saat pembukaan."
    ),
    GlossaryTerm(
      id = "broker_summary",
      term = "Broker Summary (Broksum)",
      category = GlossaryCategory.IDX,
      definition = "Rekapitulasi pembelian dan penjualan saham berdasarkan kode broker pada akhir hari perdagangan untuk memantau akumulasi/distribusi.",
      example = "Jika 1–2 broker besar memborong jauh lebih banyak dibanding rata-rata penjual, sering diindikasikan adanya akumulasi."
    ),
    GlossaryTerm(
      id = "fee_broker",
      term = "Fee Broker (Beli & Jual)",
      category = GlossaryCategory.IDX,
      definition = "Biaya transaksi yang dikenakan sekuritas setiap kali membeli dan menjual saham (biasanya beli ~0,15% dan jual ~0,25% termasuk pajak PPh final 0,1%).",
      example = "Pada trading harian, total biaya pulang-pergi ±0,40% membuat titik impas (BEP) berada sedikit di atas harga beli."
    ),
    GlossaryTerm(
      id = "delisting",
      term = "Delisting",
      category = GlossaryCategory.IDX,
      definition = "Penghapusan pencatatan saham dari Bursa Efek Indonesia (baik sukarela/voluntary maupun paksa/force delisting akibat kinerja bermasalah).",
      example = "Hindari saham dengan catatan gagal bayar utang atau suspensi panjang karena risiko delisting."
    ),

    // --- TEKNIKAL ---
    GlossaryTerm(
      id = "candlestick",
      term = "Candlestick",
      category = GlossaryCategory.TECHNICAL,
      definition = "Grafik harga berbentuk batang yang menampilkan 4 data dalam satu periode: Open (buka), High (tertinggi), Low (terendah), dan Close (tutup).",
      example = "Di aplikasi ini, candle hijau berarti harga tutup lebih tinggi/sama dari buka (naik), sedangkan pink berarti turun."
    ),
    GlossaryTerm(
      id = "support",
      term = "Support",
      shortCode = "S1 / S2",
      category = GlossaryCategory.TECHNICAL,
      definition = "Area harga bawah di mana tekanan beli biasanya cukup kuat untuk menahan atau memantulkan penurunan harga saham.",
      example = "Banyak swing trader menunggu harga memantul di S1 dengan volume mengering untuk entry berisiko kecil."
    ),
    GlossaryTerm(
      id = "resistance",
      term = "Resistance",
      shortCode = "R1 / R2",
      category = GlossaryCategory.TECHNICAL,
      definition = "Area harga atas di mana tekanan jual sering meningkat sehingga kenaikan harga tertahan atau berbalik turun.",
      example = "R1 dan R2 sering dipakai sebagai acuan rasional memasang target profit (TP1 & TP2)."
    ),
    GlossaryTerm(
      id = "breakout",
      term = "Breakout & Breakdown",
      category = GlossaryCategory.TECHNICAL,
      definition = "Breakout adalah penembusan harga ke atas menembus resistance (sinyal kuat naik), sedangkan Breakdown adalah jebol ke bawah menembus support.",
      example = "Breakout valid idealnya disertai volume transaksi lebih dari 1,5x rata-rata 20 hari."
    ),
    GlossaryTerm(
      id = "false_breakout",
      term = "False Breakout (Fakeout)",
      category = GlossaryCategory.TECHNICAL,
      definition = "Sinyal palsu saat harga sempat menembus resistance, tetapi gagal bertahan lalu jatuh kembali ke bawah level tersebut.",
      example = "Tunggu penutupan candle harian di atas resistance dengan volume tinggi untuk mengurangi risiko jebakan false breakout."
    ),
    GlossaryTerm(
      id = "pullback",
      term = "Pullback / Retracement",
      category = GlossaryCategory.TECHNICAL,
      definition = "Koreksi turun sementara dalam sebuah tren naik yang sehat sebelum harga berpotensi melanjutkan kenaikan.",
      example = "Pullback bervolume tipis menuju EMA20/S1 sering memberi titik entry yang lebih aman dibanding mengejar pucuk."
    ),
    GlossaryTerm(
      id = "ma_ema",
      term = "Moving Average & EMA",
      shortCode = "MA / EMA",
      category = GlossaryCategory.TECHNICAL,
      definition = "Garis rata-rata harga penutupan sejumlah hari tertentu. EMA (Exponential MA) memberi bobot lebih besar ke harga terbaru sehingga lebih responsif.",
      example = "Harga di atas MA20 dan MA50 menunjukkan momentum tren jangka pendek hingga menengah yang positif."
    ),
    GlossaryTerm(
      id = "golden_death_cross",
      term = "Golden Cross & Death Cross",
      category = GlossaryCategory.TECHNICAL,
      definition = "Golden Cross terjadi saat MA periode pendek memotong ke atas MA panjang (sinyal bullish). Death Cross adalah kebalikannya (sinyal bearish).",
      example = "MA50 memotong ke atas MA200 menjadi sinyal transisi tren jangka panjang dari turun ke naik."
    ),
    GlossaryTerm(
      id = "rsi",
      term = "Relative Strength Index",
      shortCode = "RSI",
      category = GlossaryCategory.TECHNICAL,
      definition = "Indikator momentum skala 0–100. Di atas 70 disebut jenuh beli (overbought), sedangkan di bawah 30 disebut jenuh jual (oversold).",
      example = "Saat RSI memantul naik dari area 30–35 di dekat support, sering muncul peluang technical rebound."
    ),
    GlossaryTerm(
      id = "macd",
      term = "Moving Average Convergence Divergence",
      shortCode = "MACD",
      category = GlossaryCategory.TECHNICAL,
      definition = "Indikator tren dan momentum yang membandingkan EMA12 dan EMA26, dilengkapi garis Signal (EMA9) dan batang Histogram.",
      example = "Histogram berubah dari merah/pink ke hijau serta garis MACD memotong ke atas Signal menandakan momentum beli menguat."
    ),
    GlossaryTerm(
      id = "bollinger_bands",
      term = "Bollinger Bands",
      shortCode = "BB",
      category = GlossaryCategory.TECHNICAL,
      definition = "Tiga garis pita volatilitas yang mengelilingi MA20 (±2 standar deviasi). Pita menyempit (squeeze) sering mendahului pergerakan besar.",
      example = "Saat BB squeeze disertai volume mulai naik, siapkan rencana breakout maupun invalidasi."
    ),
    GlossaryTerm(
      id = "vwap",
      term = "Volume Weighted Average Price",
      shortCode = "VWAP",
      category = GlossaryCategory.TECHNICAL,
      definition = "Harga rata-rata yang dibobotkan dengan besarnya volume transaksi. Sering dipakai institusi sebagai acuan harga wajar intraday.",
      example = "Untuk daytrade, lebih sehat membeli ketika harga bertahan di atas VWAP."
    ),
    GlossaryTerm(
      id = "atr",
      term = "Average True Range",
      shortCode = "ATR",
      category = GlossaryCategory.TECHNICAL,
      definition = "Indikator pengukur rata-rata rentang volatilitas harga harian dalam rupiah atau persen.",
      example = "Jika ATR saham Rp 50, menaruh stop loss hanya Rp 10 terlalu sempit karena mudah tersentuh noise harian."
    ),
    GlossaryTerm(
      id = "adx",
      term = "Average Directional Index",
      shortCode = "ADX",
      category = GlossaryCategory.TECHNICAL,
      definition = "Indikator kekuatan tren (bukan arah). Nilai di atas 25 menandakan tren kuat, di bawah 20 menandakan pasar sideways.",
      example = "Gunakan strategi trend-following/pullback saat ADX > 25."
    ),
    GlossaryTerm(
      id = "pivot_point",
      term = "Pivot Point",
      shortCode = "PP",
      category = GlossaryCategory.TECHNICAL,
      definition = "Level harga acuan keseimbangan yang dihitung dari High, Low, dan Close periode sebelumnya untuk memetakan support & resistance intraday.",
      example = "Jika harga dibuka di atas PP, bias harian cenderung bullish menuju R1.",
      formula = "PP = (High + Low + Close) ÷ 3"
    ),
    GlossaryTerm(
      id = "divergence",
      term = "Divergence (Bullish & Bearish)",
      category = GlossaryCategory.TECHNICAL,
      definition = "Ketidakselarasan antara arah harga dan indikator (seperti RSI/MACD). Bullish divergence muncul saat harga mencetak low lebih rendah tetapi RSI membentuk low lebih tinggi.",
      example = "Divergence sering memberi peringatan dini pelemahan momentum sebelum harga benar-benar berbalik arah."
    ),

    // --- VOLUME & BANDAR ---
    GlossaryTerm(
      id = "akumulasi",
      term = "Akumulasi",
      category = GlossaryCategory.BANDAR,
      definition = "Fase pengumpulan saham secara bertahap oleh pelaku modal besar/institusi saat harga masih tenang atau bergerak sideways.",
      example = "Ciri proxy OHLCV akumulasi: CMF positif, OBV naik perlahan, dan volume lebih tebal saat candle hijau dibanding pink."
    ),
    GlossaryTerm(
      id = "distribusi",
      term = "Distribusi",
      category = GlossaryCategory.BANDAR,
      definition = "Fase pelepasan barang/penjualan saham dalam jumlah besar oleh pelaku besar kepada ritel setelah harga mengalami kenaikan.",
      example = "Lonjakan volume tinggi di pucuk harga dengan candle berekor atas panjang patut diwaspadai sebagai distribusi."
    ),
    GlossaryTerm(
      id = "markup_markdown",
      term = "Mark-Up & Mark-Down",
      category = GlossaryCategory.BANDAR,
      definition = "Mark-Up adalah fase pengerekan harga naik setelah akumulasi selesai. Mark-Down adalah fase penurunan harga tajam setelah distribusi.",
      example = "Trader swing paling optimal menunggangi awal fase Mark-Up hingga muncul tanda distribusi."
    ),
    GlossaryTerm(
      id = "haka_haki",
      term = "HAKA & HAKI",
      shortCode = "HAKA/HAKI",
      category = GlossaryCategory.BANDAR,
      definition = "HAKA (Hajar Kanan): langsung membeli di kolom Offer agar segera dapat barang. HAKI (Hajar Kiri): langsung menjual di kolom Bid agar segera terjual.",
      example = "Dominasi HAKA dengan volume tebal menunjukkan urgensi beli yang kuat dari pelaku pasar."
    ),
    GlossaryTerm(
      id = "obv",
      term = "On-Balance Volume",
      shortCode = "OBV",
      category = GlossaryCategory.BANDAR,
      definition = "Indikator volume kumulatif: menambahkan volume pada hari naik dan mengurangi pada hari turun untuk melacak arus uang.",
      example = "Jika harga sideways tetapi garis OBV menanjak naik, ada indikasi akumulasi diam-diam."
    ),
    GlossaryTerm(
      id = "cmf",
      term = "Chaikin Money Flow",
      shortCode = "CMF",
      category = GlossaryCategory.BANDAR,
      definition = "Mengukur tekanan beli/jual berbasis posisi harga penutupan terhadap rentang High-Low dan volumenya dalam 20 hari.",
      example = "CMF konsisten di atas 0 menandakan mayoritas penutupan berada di dekat harga tertinggi (akumulasi)."
    ),
    GlossaryTerm(
      id = "mfi",
      term = "Money Flow Index",
      shortCode = "MFI",
      category = GlossaryCategory.BANDAR,
      definition = "Sering dijuluki 'RSI berbobot volume' karena memasukkan nilai transaksi (harga × volume) ke dalam perhitungan skala 0–100.",
      example = "MFI di kisaran 50–75 menunjukkan arus uang masuk yang sehat; di atas 80 rawan jenuh beli."
    ),
    GlossaryTerm(
      id = "rvol",
      term = "Relative Volume",
      shortCode = "RVol",
      category = GlossaryCategory.BANDAR,
      definition = "Perbandingan volume hari ini terhadap rata-rata volume 20 hari terakhir.",
      example = "RVol 2,5x artinya aktivitas transaksi hari ini 2,5 kali lebih ramai daripada rata-rata biasanya.",
      formula = "RVol = Volume Hari Ini ÷ Rata-rata Volume 20H"
    ),
    GlossaryTerm(
      id = "avg_up_down",
      term = "Average Up & Average Down",
      category = GlossaryCategory.BANDAR,
      definition = "Average Up menambah lot saat posisi sudah untung mengikuti tren. Average Down menambah lot saat posisi rugi untuk menurunkan harga rata-rata.",
      example = "Trader sukses membatasi average down pada saham downtrend karena memperbesar risiko nyangkut."
    ),
    GlossaryTerm(
      id = "foreign_flow",
      term = "Net Foreign Buy / Sell",
      shortCode = "NFB / NFS",
      category = GlossaryCategory.BANDAR,
      definition = "Selisih nilai pembelian dan penjualan investor asing pada suatu saham atau IHSG dalam satu periode.",
      example = "Net Foreign Buy beruntun di saham berkapitalisasi besar sering menopang kelanjutan tren naik."
    ),

    // --- FUNDAMENTAL ---
    GlossaryTerm(
      id = "eps",
      term = "Earning Per Share",
      shortCode = "EPS",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Besarnya laba bersih perusahaan yang dihasilkan untuk setiap satu lembar saham beredar.",
      example = "Pertumbuhan EPS tahunan yang konsisten mencerminkan ekspansi bisnis yang sehat.",
      formula = "EPS = Laba Bersih ÷ Jumlah Saham Beredar"
    ),
    GlossaryTerm(
      id = "per",
      term = "Price to Earnings Ratio",
      shortCode = "PER",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Rasio perbandingan harga saham terhadap laba per lembar (EPS) untuk menilai seberapa mahal valuasi dibanding labanya.",
      example = "Bandingkan PER emiten dengan rata-rata industri sejenisnya, bukan semata-mata angka absolut.",
      formula = "PER = Harga Saham ÷ EPS"
    ),
    GlossaryTerm(
      id = "pbv",
      term = "Price to Book Value",
      shortCode = "PBV",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Perbandingan harga saham terhadap nilai buku ekuitas bersih per lembar saham.",
      example = "PBV < 1x berarti pasar menghargai saham di bawah nilai ekuitas bersihnya (namun tetap cek kualitas labanya).",
      formula = "PBV = Harga Saham ÷ Nilai Buku per Lembar (BVPS)"
    ),
    GlossaryTerm(
      id = "roe",
      term = "Return on Equity",
      shortCode = "ROE",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Mengukur efisiensi manajemen dalam menghasilkan laba bersih dari modal sendiri (ekuitas).",
      example = "ROE konsisten di atas 12%–15% umumnya menandakan profitabilitas bisnis yang kuat.",
      formula = "ROE = (Laba Bersih ÷ Ekuitas) × 100%"
    ),
    GlossaryTerm(
      id = "der",
      term = "Debt to Equity Ratio",
      shortCode = "DER",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Rasio total utang dibandingkan total ekuitas perusahaan untuk menilai tingkat risiko leverage keuangan.",
      example = "DER di bawah 1x (100%) umumnya dianggap lebih konservatif untuk sektor non-keuangan.",
      formula = "DER = Total Utang ÷ Total Ekuitas"
    ),
    GlossaryTerm(
      id = "dividend_yield",
      term = "Dividend Yield",
      category = GlossaryCategory.FUNDAMENTAL,
      definition = "Persentase imbal hasil dividen tahunan dibanding harga beli saham saat ini.",
      example = "Dividen Rp 80/lembar pada harga saham Rp 1.000 setara dividend yield 8%.",
      formula = "Yield = (Dividen per Lembar ÷ Harga Saham) × 100%"
    ),

    // --- AKSI KORPORASI ---
    GlossaryTerm(
      id = "ipo",
      term = "Initial Public Offering",
      shortCode = "IPO",
      category = GlossaryCategory.ACTION,
      definition = "Penawaran saham perdana sebuah perusahaan kepada masyarakat umum agar resmi melantai di bursa.",
      example = "Investor dapat memesan saham IPO melalui sistem e-IPO sebelum tanggal pencatatan (listing)."
    ),
    GlossaryTerm(
      id = "stock_split",
      term = "Stock Split & Reverse Stock",
      category = GlossaryCategory.ACTION,
      definition = "Stock Split memecah 1 saham menjadi lebih banyak agar harga per lembar lebih terjangkau. Reverse Stock menggabungkan beberapa saham menjadi 1 lembar.",
      example = "Stock split 1:5 membuat harga Rp 5.000 menjadi Rp 1.000 namun jumlah lembar naik 5x lipat (nilai total tetap sama)."
    ),
    GlossaryTerm(
      id = "right_issue",
      term = "Right Issue (HMETD)",
      shortCode = "HMETD",
      category = GlossaryCategory.ACTION,
      definition = "Penerbitan saham baru dengan memberikan hak memesan terlebih dahulu kepada pemegang saham lama untuk menambah modal emiten.",
      example = "Pemegang saham lama yang tidak menebus haknya berpotensi mengalami dilusi persentase kepemilikan."
    ),
    GlossaryTerm(
      id = "buyback",
      term = "Share Buyback",
      category = GlossaryCategory.ACTION,
      definition = "Aksi emiten membeli kembali sahamnya sendiri dari pasar terbuka, biasanya saat manajemen menilai harga saham sedang terdiskon.",
      example = "Buyback dapat mengurangi jumlah saham beredar sehingga meningkatkan EPS."
    ),
    GlossaryTerm(
      id = "cum_ex_date",
      term = "Cum Date & Ex Date",
      category = GlossaryCategory.ACTION,
      definition = "Cum Date adalah hari terakhir membeli saham agar berhak atas dividen/aksi korporasi. Ex Date adalah hari pertama pembeli sudah tidak lagi berhak.",
      example = "Harga saham sering terkoreksi di hari Ex Date (dividend trap) sebesar kira-kira nilai dividennya."
    ),
    GlossaryTerm(
      id = "rups",
      term = "RUPS",
      shortCode = "RUPS",
      category = GlossaryCategory.ACTION,
      definition = "Rapat Umum Pemegang Saham yang memegang kekuasaan tertinggi menentukan dividen, pergantian direksi, dan aksi korporasi.",
      example = "Keputusan nominal dividen final biasanya diumumkan segera setelah RUPS Tahunan berakhir."
    ),

    // --- SYARIAH ---
    GlossaryTerm(
      id = "issi",
      term = "Indeks Saham Syariah Indonesia",
      shortCode = "ISSI",
      category = GlossaryCategory.SYARIAH,
      definition = "Indeks komposit yang mencakup seluruh saham syariah yang terdaftar dalam Daftar Efek Syariah (DES) di BEI.",
      example = "ISSI dievaluasi secara berkala setiap 6 bulan (Mei & November) oleh OJK dan BEI."
    ),
    GlossaryTerm(
      id = "jii70",
      term = "Jakarta Islamic Index 70",
      shortCode = "JII70",
      category = GlossaryCategory.SYARIAH,
      definition = "Indeks berisi 70 saham syariah paling likuid dengan kapitalisasi pasar terbesar di Bursa Efek Indonesia.",
      example = "JII70 sangat cocok dijadikan daftar pantau utama bagi trader syariah yang mengutamakan likuiditas."
    ),
    GlossaryTerm(
      id = "des",
      term = "Daftar Efek Syariah",
      shortCode = "DES",
      category = GlossaryCategory.SYARIAH,
      definition = "Daftar resmi efek (termasuk saham) yang telah diseleksi OJK tidak bertentangan dengan prinsip syariah Islam.",
      example = "Syarat utama DES: kegiatan usaha halal, total utang berbasis bunga ≤ 45% total aset, dan pendapatan non-halal ≤ 10%."
    ),
    GlossaryTerm(
      id = "cleansing",
      term = "Pembersihan Pendapatan (Cleansing)",
      category = GlossaryCategory.SYARIAH,
      definition = "Proses menyisihkan sebagian kecil keuntungan/dividen yang berasal dari pendapatan non-halal emiten (mis. bunga bank) untuk disalurkan sebagai dana sosial.",
      example = "Investor syariah biasanya menghitung proporsi pembersihan dari laporan keuangan tahunan emiten."
    ),

    // --- RISIKO & PSIKOLOGI ---
    GlossaryTerm(
      id = "stop_loss",
      term = "Stop Loss (Cut Loss)",
      shortCode = "SL",
      category = GlossaryCategory.RISK,
      definition = "Batas harga keluar otomatis untuk membatasi kerugian ketika pergerakan pasar berlawanan dengan rencana analisa.",
      example = "Cut loss -4% jauh lebih mudah dipulihkan dibanding menahan rugi hingga -50%."
    ),
    GlossaryTerm(
      id = "trailing_stop",
      term = "Trailing Stop",
      category = GlossaryCategory.RISK,
      definition = "Perintah Stop Loss dinamis yang digeser naik mengikuti kenaikan harga saham untuk mengunci keuntungan yang sudah didapat.",
      example = "Jika saham sudah naik +12%, geser trailing stop ke +5% agar profit minimal tetap aman jika harga berbalik."
    ),
    GlossaryTerm(
      id = "risk_reward",
      term = "Risk / Reward Ratio",
      shortCode = "R:R",
      category = GlossaryCategory.RISK,
      definition = "Perbandingan potensi kerugian (risiko ke SL) terhadap potensi keuntungan (target ke TP).",
      example = "Risiko Rp 100 untuk target Rp 300 berarti rasio R:R = 1 : 3.",
      formula = "R:R = (Target Profit − Entry) ÷ (Entry − Stop Loss)"
    ),
    GlossaryTerm(
      id = "position_sizing",
      term = "Position Sizing",
      category = GlossaryCategory.RISK,
      definition = "Teknik mengatur jumlah lot pembelian berdasarkan persentase risiko modal dan jarak Stop Loss agar kerugian selalu terkendali.",
      example = "Gunakan Simulator Anti Boncos di menu Tips untuk menghitung lot ideal secara otomatis.",
      formula = "Lot = (Modal × %Risiko) ÷ ((Entry − SL + Fee) × 100)"
    ),
    GlossaryTerm(
      id = "drawdown",
      term = "Drawdown",
      category = GlossaryCategory.RISK,
      definition = "Penurunan nilai portofolio dari titik puncak tertinggi menuju titik terendahnya dalam periode tertentu.",
      example = "Drawdown -50% membutuhkan kenaikan +100% hanya untuk kembali ke modal awal."
    ),
    GlossaryTerm(
      id = "fomo",
      term = "Fear of Missing Out",
      shortCode = "FOMO",
      category = GlossaryCategory.RISK,
      definition = "Dorongan emosional membeli saham hanya karena takut ketinggalan saat melihat harga sudah melesat tinggi atau ramai dibicarakan.",
      example = "FOMO merupakan salah satu penyebab tersering trader nyangkut di pucuk resistance."
    ),
    GlossaryTerm(
      id = "revenge_trading",
      term = "Revenge Trading",
      category = GlossaryCategory.RISK,
      definition = "Perilaku membalas kekalahan dengan langsung masuk transaksi baru secara gegabah dan lot diperbesar setelah terkena rugi.",
      example = "Tetapkan batas rugi harian — bila tersentuh, istirahat total sampai hari bursa berikutnya."
    ),
    GlossaryTerm(
      id = "overtrading",
      term = "Overtrading",
      category = GlossaryCategory.RISK,
      definition = "Terlalu sering melakukan transaksi tanpa setup yang jelas sehingga modal terkikis oleh kesalahan analisa dan fee broker.",
      example = "Kualitas setup jauh lebih menentukan hasil akhir daripada banyaknya frekuensi transaksi."
    ),
    GlossaryTerm(
      id = "bep",
      term = "Break Even Point",
      shortCode = "BEP",
      category = GlossaryCategory.RISK,
      definition = "Harga titik impas di mana penjualan saham menghasilkan keuntungan bersih Rp 0 setelah memperhitungkan biaya beli dan jual.",
      example = "Dengan fee beli 0,15% dan jual 0,25%, BEP berada sekitar +0,40% di atas harga beli."
    ),
    GlossaryTerm(
      id = "nyangkut",
      term = "Nyangkut",
      category = GlossaryCategory.RISK,
      definition = "Istilah populer untuk posisi saham yang mengalami kerugian cukup dalam karena tidak segera cut loss hingga modal tertahan lama.",
      example = "Disiplin rencana entry dan SL sejak awal adalah kunci utama terhindar dari jebakan nyangkut."
    )
  )
}
