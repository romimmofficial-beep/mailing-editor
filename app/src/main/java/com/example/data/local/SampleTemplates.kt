package com.example.data.local

import com.example.data.model.LetterProject
import com.example.data.model.TemplateField

object SampleTemplates {
    fun initialProjects(): List<LetterProject> {
        val now = System.currentTimeMillis()
        return listOf(
            LetterProject(
                id = 0L,
                title = "Surat Undangan Rapat",
                category = "Undangan",
                letterheadTitle = "PT NUSANTARA KREASI MANDIRI",
                letterheadSubtitle = "Divisi Operasional & Komunikasi Korporat",
                letterheadAddress = "Jl. Jenderal Sudirman Kav. 45, Jakarta Selatan 12930 • Telp. (021) 555-0192",
                bodyTemplate = """Nomor     : {{nomor_surat}}
Perihal   : Undangan Rapat Koordinasi
Lampiran  : -

Kepada Yth.
{{nama_penerima}}
{{jabatan}} — {{instansi}}
Di tempat

Dengan hormat,

Sehubungan dengan penyusunan rencana kerja triwulan berikutnya, kami mengundang Bapak/Ibu untuk menghadiri rapat koordinasi yang akan dilaksanakan pada:

Hari / Tanggal : {{hari_tanggal}}
Waktu          : {{waktu}}
Tempat         : {{tempat}}
Agenda         : {{agenda}}

Mengingat pentingnya agenda tersebut, kami berharap Bapak/Ibu dapat hadir tepat pada waktunya. Untuk konfirmasi kehadiran, silakan menghubungi sekretariat kami.

Demikian surat undangan ini kami sampaikan. Atas perhatian dan kehadirannya, kami ucapkan terima kasih.

Hormat kami,
Sekretaris Perusahaan
PT Nusantara Kreasi Mandiri""".trimIndent(),
                fontStyle = LetterProject.FONT_SERIF,
                fields = listOf(
                    TemplateField("nomor_surat", "Nomor Surat", "042/UND/NKM/XII/2026"),
                    TemplateField("nama_penerima", "Nama Penerima", "Budi Santoso"),
                    TemplateField("jabatan", "Jabatan", "Manajer Pemasaran"),
                    TemplateField("instansi", "Instansi", "CV Maju Bersama"),
                    TemplateField("hari_tanggal", "Hari / Tanggal", "Selasa, 12 Januari 2027"),
                    TemplateField("waktu", "Waktu", "09.30 WIB - selesai"),
                    TemplateField("tempat", "Tempat", "Ruang Rapat Garuda Lt. 4"),
                    TemplateField("agenda", "Agenda", "Evaluasi Distribusi Q4 & Target Q1")
                ),
                rows = listOf(
                    mapOf(
                        "nomor_surat" to "042/UND/NKM/XII/2026",
                        "nama_penerima" to "Budi Santoso",
                        "jabatan" to "Manajer Pemasaran",
                        "instansi" to "CV Maju Bersama",
                        "hari_tanggal" to "Selasa, 12 Januari 2027",
                        "waktu" to "09.30 WIB - selesai",
                        "tempat" to "Ruang Rapat Garuda Lt. 4",
                        "agenda" to "Evaluasi Distribusi Q4 & Target Q1"
                    ),
                    mapOf(
                        "nomor_surat" to "043/UND/NKM/XII/2026",
                        "nama_penerima" to "Siti Rahmawati",
                        "jabatan" to "Kepala Pengadaan",
                        "instansi" to "PT Sinar Abadi Logistik",
                        "hari_tanggal" to "Selasa, 12 Januari 2027",
                        "waktu" to "09.30 WIB - selesai",
                        "tempat" to "Ruang Rapat Garuda Lt. 4",
                        "agenda" to "Evaluasi Distribusi Q4 & Target Q1"
                    ),
                    mapOf(
                        "nomor_surat" to "044/UND/NKM/XII/2026",
                        "nama_penerima" to "Hendra Wijaya",
                        "jabatan" to "Direktur Operasional",
                        "instansi" to "Koperasi Karya Sejahtera",
                        "hari_tanggal" to "Selasa, 12 Januari 2027",
                        "waktu" to "09.30 WIB - selesai",
                        "tempat" to "Ruang Rapat Garuda Lt. 4",
                        "agenda" to "Evaluasi Distribusi Q4 & Target Q1"
                    )
                ),
                sourceFileName = "template_undangan_rapat.docx",
                updatedAt = now
            ),
            LetterProject(
                id = 0L,
                title = "Surat Keterangan Kerja",
                category = "Kepegawaian",
                letterheadTitle = "PT ARTHA DIGITAL INDONESIA",
                letterheadSubtitle = "Human Capital & General Affairs",
                letterheadAddress = "Jl. Asia Afrika No. 120, Bandung 40261 • hr@arthadigital.co.id",
                bodyTemplate = """SURAT KETERANGAN KERJA
Nomor: {{nomor_surat}}

Yang bertanda tangan di bawah ini menerangkan bahwa:

Nama Lengkap    : {{nama_karyawan}}
NIK / ID Pegawai: {{nik}}
Jabatan         : {{jabatan}}
Divisi          : {{divisi}}
Tanggal Masuk   : {{tanggal_masuk}}

Adalah benar karyawan aktif yang bekerja di PT Artha Digital Indonesia dan menunjukkan kinerja serta dedikasi yang baik selama masa kerja.

Surat keterangan ini diterbitkan untuk keperluan {{keperluan}} dan agar dapat dipergunakan sebagaimana mestinya.

Bandung, {{tanggal_surat}}

Hormat kami,
Kepala Divisi HRD
PT Artha Digital Indonesia""".trimIndent(),
                fontStyle = LetterProject.FONT_SERIF,
                fields = listOf(
                    TemplateField("nomor_surat", "Nomor Surat", "118/HRD/SKK/XII/2026"),
                    TemplateField("nama_karyawan", "Nama Karyawan", "Rina Kartika"),
                    TemplateField("nik", "NIK", "ADI-2023-089"),
                    TemplateField("jabatan", "Jabatan", "Analis Keuangan Senior"),
                    TemplateField("divisi", "Divisi", "Finance & Accounting"),
                    TemplateField("tanggal_masuk", "Tanggal Masuk", "15 Maret 2023"),
                    TemplateField("keperluan", "Keperluan", "Pengajuan KPR Bank Mandiri"),
                    TemplateField("tanggal_surat", "Tanggal Surat", "30 Desember 2026")
                ),
                rows = listOf(
                    mapOf(
                        "nomor_surat" to "118/HRD/SKK/XII/2026",
                        "nama_karyawan" to "Rina Kartika",
                        "nik" to "ADI-2023-089",
                        "jabatan" to "Analis Keuangan Senior",
                        "divisi" to "Finance & Accounting",
                        "tanggal_masuk" to "15 Maret 2023",
                        "keperluan" to "Pengajuan KPR Bank Mandiri",
                        "tanggal_surat" to "30 Desember 2026"
                    ),
                    mapOf(
                        "nomor_surat" to "119/HRD/SKK/XII/2026",
                        "nama_karyawan" to "Dimas Pratama",
                        "nik" to "ADI-2024-014",
                        "jabatan" to "Software Engineer",
                        "divisi" to "Product Engineering",
                        "tanggal_masuk" to "02 Februari 2024",
                        "keperluan" to "Pembuatan Visa Kunjungan Jepang",
                        "tanggal_surat" to "30 Desember 2026"
                    )
                ),
                sourceFileName = "surat_keterangan_kerja.docx",
                updatedAt = now - 3600_000L
            ),
            LetterProject(
                id = 0L,
                title = "Surat Penawaran Kerjasama",
                category = "Bisnis",
                letterheadTitle = "SOLUSINDO MITRA TEKNOLOGI",
                letterheadSubtitle = "Layanan Sistem Informasi & Otomasi Bisnis",
                letterheadAddress = "Ruko Graha Mas Blok C-12, Surabaya 60245 • halo@solusindo.id",
                bodyTemplate = """Nomor   : {{nomor_surat}}
Perihal : Penawaran Kerjasama {{nama_layanan}}

Kepada Yth.
Bapak/Ibu {{nama_pic}}
{{nama_perusahaan}}
{{alamat_perusahaan}}

Dengan hormat,

Melalui surat ini, kami bermaksud menyampaikan penawaran layanan {{nama_layanan}} guna mendukung efisiensi operasional di {{nama_perusahaan}}.

Adapun estimasi investasi yang kami tawarkan adalah sebesar {{nilai_penawaran}} dengan masa berlaku penawaran hingga {{masa_berlaku}}. Rincian fitur serta jadwal implementasi dapat kami presentasikan sesuai waktu yang Bapak/Ibu tentukan.

Atas perhatian dan kesempatan kerjasama yang baik ini, kami ucapkan terima kasih.

Salam hangat,
Tim Kemitraan Bisnis
Solusindo Mitra Teknologi""".trimIndent(),
                fontStyle = LetterProject.FONT_SANS,
                fields = listOf(
                    TemplateField("nomor_surat", "Nomor Surat", "077/PNW/SMT/XII/2026"),
                    TemplateField("nama_pic", "Nama PIC", "Andi Gunawan"),
                    TemplateField("nama_perusahaan", "Nama Perusahaan", "PT Berkah Pangan"),
                    TemplateField("alamat_perusahaan", "Alamat Perusahaan", "Jl. Darmo No. 28, Surabaya"),
                    TemplateField("nama_layanan", "Nama Layanan", "Integrasi Inventori Cloud"),
                    TemplateField("nilai_penawaran", "Nilai Penawaran", "Rp 24.500.000"),
                    TemplateField("masa_berlaku", "Masa Berlaku", "31 Januari 2027")
                ),
                rows = listOf(
                    mapOf(
                        "nomor_surat" to "077/PNW/SMT/XII/2026",
                        "nama_pic" to "Andi Gunawan",
                        "nama_perusahaan" to "PT Berkah Pangan",
                        "alamat_perusahaan" to "Jl. Darmo No. 28, Surabaya",
                        "nama_layanan" to "Integrasi Inventori Cloud",
                        "nilai_penawaran" to "Rp 24.500.000",
                        "masa_berlaku" to "31 Januari 2027"
                    )
                ),
                sourceFileName = "penawaran_kerjasama.txt",
                updatedAt = now - 7200_000L
            )
        )
    }
}
