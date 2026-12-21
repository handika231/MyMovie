# MovieApp — Dokumentasi Proyek & System Design

Aplikasi Android katalog film berbasis [TMDB API](https://developer.themoviedb.org/): pengguna memilih genre,
menjelajahi film populer di genre tersebut, membuka detail film, memutar trailer YouTube langsung di
layar detail, dan membaca review pengguna.

## Daftar isi

1. [Ringkasan](#1-ringkasan)
2. [Cara menjalankan](#2-cara-menjalankan)
3. [Tech stack](#3-tech-stack)
4. [System design](#4-system-design)
5. [Testing & kualitas](#5-testing--kualitas)
6. [Keputusan desain (ADR)](#6-keputusan-desain-adr)
7. [Batasan & pengembangan lanjutan](#7-batasan--pengembangan-lanjutan)
8. [Verifikasi](#8-verifikasi)

---

## 1. Ringkasan

| | |
|---|---|
| Platform | Android, `minSdk` 24, `targetSdk` 37 |
| Bahasa & UI | 100% Kotlin, Jetpack Compose, Material 3 (tema terang & gelap) |
| Modul | Satu modul Gradle `:app`, package `com.app.mymovie` |
| Sumber data | TMDB API v3 (`https://api.themoviedb.org/3/`) |
| Arsitektur | MVVM + unidirectional data flow, lapisan `presentation → domain ← data` |

### Kebutuhan fungsional

| ID | Kebutuhan | Implementasi utama |
|---|---|---|
| FR-1 | Menampilkan daftar genre film resmi | `GenresViewModel`, `GenresScreen` |
| FR-2 | Menampilkan film per genre, ber-paging | `MoviePagingSource`, `MoviesViewModel`, `MoviesScreen` (grid 3 kolom) |
| FR-3 | Detail film dan trailer YouTube diputar di layar detail | `MovieDetailViewModel`, `SelectTrailerUseCase`, `TrailerSection` |
| FR-4 | Review pengguna, ber-paging | `ReviewPagingSource`, `reviewsSection()` |

### Kebutuhan non-fungsional

| ID | Kebutuhan | Implementasi utama |
|---|---|---|
| NFR-1 | API key dari `local.properties` lewat Gradle, tidak pernah ditulis di source | `app/build.gradle.kts` → `BuildConfig.TMDB_API_KEY` → `ApiKeyInterceptor` |
| NFR-2 | Line coverage minimal 80% | Kover `verify { rule { minBound(80) } }` |
| NFR-3 | Endpoint ber-paging memakai Paging 3 | `TmdbPagingSource` |
| NFR-4 | HTTP 5xx → halaman Error 500, tanpa koneksi → halaman Offline | `ErrorMapper`, `toStatePageContent()` |
| NFR-5 | Certificate pinning ke TMDB API | `tmdbCertificatePinner` |

---

## 2. Cara menjalankan

### Prasyarat

- Android Studio versi terbaru yang mendukung AGP 9.4.0 dan `compileSdk` 37 (minor 1).
- JDK 21 untuk Gradle daemon (`gradle/gradle-daemon-jvm.properties`, `toolchainVersion=21`).
  detekt 1.23.8 tidak berjalan di JDK 25.
- API key TMDB (gratis, dari akun themoviedb.org).

### Konfigurasi API key

Buat atau edit `local.properties` di root proyek (file ini tidak boleh dibagikan):

```properties
TMDB_API_KEY=your_key_here
```

Tanpa key, build dan unit test tetap jalan (Gradle hanya memberi peringatan), tetapi aplikasi tidak
bisa memuat data dari TMDB.

### Perintah

```bash
./gradlew :app:assembleDebug            # build APK debug
./gradlew :app:installDebug             # pasang ke perangkat
./gradlew :app:testDebugUnitTest        # unit test
./gradlew :app:koverVerifyDebug         # gagal jika line coverage < 80%
./gradlew :app:koverPrintCoverageDebug  # cetak angka coverage di terminal
./gradlew :app:koverHtmlReportDebug     # laporan: app/build/reports/kover/htmlDebug/index.html
./gradlew ktlintCheck detekt :app:lintDebug
```

Di Windows gunakan `gradlew.bat`.

---

## 3. Tech stack

Semua versi dikunci di `gradle/libs.versions.toml`; tidak memakai versi alpha, beta, RC, atau dinamis.

| Kebutuhan | Library | Versi | Alasan |
|---|---|---|---|
| Build | Android Gradle Plugin / Gradle | 9.4.0 / 9.6.0 | AGP 9 dengan Kotlin bawaan |
| Bahasa | Kotlin (via plugin Compose compiler di root) | 2.5.0 | Menaikkan Kotlin bawaan AGP (2.2.10) agar kompatibel dengan library |
| UI | Compose BOM, Material 3 | 2026.12.00 | UI deklaratif, tema terang/gelap |
| Navigasi | Navigation 3 + `lifecycle-viewmodel-navigation3` | 1.2.2 / 2.11.1 | Back stack sebagai state yang bisa disimpan, ViewModel per entry |
| Lifecycle | `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` | 2.11.1 | `collectAsStateWithLifecycle()` |
| DI | Koin (Android, Compose, ViewModel) | 4.2.2 | DI ringan tanpa KSP/kapt |
| Network | Retrofit + `converter-kotlinx-serialization` | 3.0.0 | Definisi API deklaratif |
| HTTP | OkHttp + logging interceptor | 5.5.1 | Interceptor, `CertificatePinner` |
| JSON | kotlinx.serialization | 1.13.0 | Tanpa refleksi, `ignoreUnknownKeys` |
| Paging | Paging 3 (`runtime`, `compose`, `testing`) | 3.5.3 | Infinite scroll dengan load state |
| Gambar | Coil 3 (Compose + OkHttp) | 3.7.0 | Memuat poster dan backdrop |
| Animasi | Lottie Compose | 6.7.1 | Animasi halaman state dari `res/raw` |
| Trailer | android-youtube-player `core` | 13.1.0 | Memutar YouTube inline |
| Async | Coroutines, Flow | 1.11.0 | `suspend` untuk satu kali muat, `Flow` untuk stream |
| HTTP inspector | Chucker (`library` debug, `library-no-op` release) | 4.4.0 | Inspeksi request di build debug |
| Unit test | JUnit 4, MockWebServer, `okhttp-tls`, coroutines-test | 4.13.2 / 5.5.1 / 5.5.1 / 1.11.0 | Test jaringan nyata secara lokal, termasuk TLS |
| Coverage | Kover | 0.9.11 | Laporan dan verifikasi coverage |
| Style | ktlint Gradle plugin / ktlint, detekt | 15.0.1 / 1.8.0, 1.23.8 | Format dan analisis statis |

Library yang sengaja **tidak** dipakai: KSP, kapt, RxJava, LiveData, MockK, Mockito, Turbine.

---

## 4. System design

### 4.1 Arsitektur berlapis

```mermaid
flowchart TB
  subgraph presentation["presentation"]
    Route["XxxRoute<br/>(ambil ViewModel, collect state)"]
    Screen["XxxScreen<br/>(stateless, previewable)"]
    VM["XxxViewModel<br/>StateFlow&lt;UiState&gt; + Flow&lt;PagingData&gt;"]
  end
  subgraph domain["domain"]
    Model["model: Genre, Movie, MovieDetail, Video, Trailer, Review"]
    Repo["MovieRepository (interface)"]
    UC["SelectTrailerUseCase"]
  end
  subgraph data["data"]
    Impl["MovieRepositoryImpl"]
    Paging["MoviePagingSource / ReviewPagingSource"]
    Api["TmdbApi + DTO"]
    Mapper["mapper: DTO → domain"]
  end
  subgraph core["core"]
    Err["error: AppError, ErrorMapper"]
    Net["network: interceptor, pinning, ConnectivityChecker"]
    UI["ui: StatePage, AppTopBar, theme"]
  end
  Route --> VM
  Route --> Screen
  VM --> Repo
  VM --> UC
  Impl -. implements .-> Repo
  Impl --> Paging
  Impl --> Api
  Paging --> Api
  Impl --> Mapper
  Impl --> Err
  Api --> Net
  Screen --> UI
```

| Lapisan | Aturan |
|---|---|
| `domain` | Tanpa tipe Android, Retrofit, atau DTO. Satu-satunya pengecualian `PagingData`. Use case hanya dibuat bila berisi logika (`SelectTrailerUseCase`). |
| `data` | Field DTO nullable atau punya default (kecuali `id`). DTO tidak keluar dari `data`; mapper mengubahnya ke model domain. Semua kegagalan diterjemahkan ke `AppError`. |
| `presentation` | Satu `StateFlow<UiState>` per ViewModel; `PagingData` sebagai `Flow` terpisah dengan `cachedIn(viewModelScope)`. Composable tidak memanggil repository; ViewModel tidak memegang `Context`. |
| `core` | Kode bersama: pemetaan error, jaringan, komponen UI, tema. |

### 4.2 Struktur package

```
com.app.mymovie
├── MovieApplication.kt   Start Koin, ImageLoader Coil dengan OkHttpClient sendiri
├── MainActivity.kt       Edge-to-edge, tema, AppNavDisplay; izin notifikasi Chucker (debug)
├── di/                   Modul Koin: appModule, networkModule, dataModule, presentationModule
├── core/
│   ├── error/            AppError, AppException, ErrorMapper, Throwable.toAppError()
│   ├── network/          ApiKeyInterceptor, LanguageInterceptor, pinning, ConnectivityChecker, factory OkHttp/Retrofit
│   └── ui/               StatePage (Error/Empty/Loading), StatePageContent, AppTopBar, theme/
├── navigation/           AppRoute (NavKey), AppNavDisplay
├── data/
│   ├── remote/           TmdbApi, DTO (Genre, Movie, MovieDetail, Review, Paged)
│   ├── paging/           TmdbPagingSource (basis), MoviePagingSource, ReviewPagingSource
│   ├── mapper/           GenreMapper, MovieMapper, MovieDetailMapper, ReviewMapper
│   └── repository/       MovieRepositoryImpl
├── domain/
│   ├── model/            Genre, Movie, MovieDetail, Video, Trailer, Review
│   ├── repository/       MovieRepository
│   └── usecase/          SelectTrailerUseCase
└── presentation/
    ├── genres/           GenresViewModel, GenresScreen
    ├── movies/           MoviesViewModel, MoviesScreen (+ previews)
    ├── detail/           MovieDetailViewModel, MovieDetailScreen, TrailerSection, ReviewsSection
    └── about/            AboutScreen (statis, tanpa ViewModel)
```

### 4.3 Dependency injection (Koin)

Koin dijalankan di `MovieApplication.onCreate()` dengan empat modul:

| Modul | File | Menyediakan |
|---|---|---|
| `appModule` | `di/AppModule.kt` | `CoroutineDispatcher` ber-qualifier `IoDispatcher` = `Dispatchers.IO` |
| `networkModule` | `di/NetworkModule.kt` | `ConnectivityChecker`, `ErrorMapper`, `OkHttpClient` (pinning, interceptor, logging debug, Chucker), `Retrofit` |
| `dataModule` | `di/FeatureModules.kt` | `TmdbApi`, `MovieRepository` (`MovieRepositoryImpl`), `SelectTrailerUseCase` |
| `presentationModule` | `di/FeatureModules.kt` | `GenresViewModel`, `MoviesViewModel(genreId, genreName)`, `MovieDetailViewModel(movieId)` |

Dispatcher di-inject (bukan ditulis langsung) agar unit test repository bisa memakai
`StandardTestDispatcher`. ViewModel di-scope ke entry navigasi lewat
`rememberViewModelStoreNavEntryDecorator()`, sehingga dibuang saat layar keluar dari back stack.

### 4.4 Navigasi

Route adalah `@Serializable` `NavKey` di `navigation/AppRoute.kt`:

| Route | Parameter | Layar |
|---|---|---|
| `Genres` | — | `GenresRoute` (layar awal) |
| `Movies` | `genreId`, `genreName` | `MoviesRoute` |
| `MovieDetail` | `movieId` | `MovieDetailRoute` |
| `About` | — | `AboutScreen` |

```mermaid
flowchart LR
  G["Genres"] -- "pilih genre" --> M["Movies(genreId, genreName)"]
  M -- "pilih film" --> D["MovieDetail(movieId)"]
  G -- "ikon info" --> A["About"]
  D -- "back" --> M
  M -- "back" --> G
  A -- "back" --> G
```

- Back stack dibuat dengan `rememberNavBackStack(AppRoute.Genres)`: karena route bisa diserialisasi,
  back stack bertahan saat rotasi dan process death.
- `rememberSaveableStateHolderNavEntryDecorator()` menyimpan state UI tiap entry (misalnya posisi scroll).
- Transisi: slide horizontal 300 ms untuk maju, mundur, dan predictive back.

### 4.5 Alur data

#### (a) Membuka daftar genre

```mermaid
sequenceDiagram
  participant R as GenresRoute
  participant VM as GenresViewModel
  participant Repo as MovieRepositoryImpl
  participant EM as ErrorMapper
  participant API as TmdbApi (Retrofit/OkHttp)
  participant T as TMDB
  R->>VM: collectAsStateWithLifecycle()
  VM->>VM: uiState = Loading
  VM->>Repo: getGenres()
  Repo->>EM: call { api.getGenres().toDomain() } on IoDispatcher
  EM->>API: GET genre/movie/list
  API->>T: HTTPS (pinned) + api_key + language=en-US
  T-->>API: GenreListDto
  API-->>EM: DTO
  EM-->>Repo: List<Genre>
  Repo-->>VM: List<Genre>
  VM->>VM: uiState = Content / Empty
  Note over EM,VM: Gagal → AppException(AppError) → uiState = Error(error)
  R->>VM: retry() saat user menekan Retry
```

#### (b) Paging film per genre

```mermaid
sequenceDiagram
  participant S as MoviesScreen
  participant P as Pager (pageSize 20)
  participant PS as MoviePagingSource
  participant API as TmdbApi
  S->>P: collectAsLazyPagingItems()
  P->>PS: load(key = null → page 1)
  PS->>API: discover/movie?with_genres=id&include_adult=false&sort_by=popularity.desc&page=1
  API-->>PS: PagedDto<MovieDto>
  PS->>PS: map ke Movie, buang ID yang sudah dimuat
  PS-->>P: Page(data, prevKey = null, nextKey = 2)
  S->>P: scroll mendekati akhir
  P->>PS: load(key = 2)
  Note over PS: nextKey = null bila results kosong atau page ≥ min(total_pages, 500)
```

Aturan paging (`data/paging/TmdbPagingSource.kt`):

- Mulai dari halaman 1; ukuran halaman tetap 20 dari server.
- `nextKey` `null` jika `results` kosong atau `page >= min(total_pages, 500)` (TMDB menolak halaman > 500).
- TMDB bisa mengulang film yang sama di halaman berbeda; ID yang sudah dimuat oleh `PagingSource`
  yang sama dibuang agar key `LazyVerticalGrid` tidak duplikat.
- `getRefreshKey` mengembalikan `null`, sehingga refresh selalu mulai dari halaman 1.
- Lazy list memakai `itemKey { it.id }`.

Review memakai pola yang sama lewat `ReviewPagingSource` (`movie/{id}/reviews?page=n`).

#### (c) Detail film dan trailer

```mermaid
sequenceDiagram
  participant VM as MovieDetailViewModel
  participant Repo as MovieRepositoryImpl
  participant UC as SelectTrailerUseCase
  participant UI as MovieDetailScreen
  VM->>Repo: getMovieDetail(movieId)
  Repo->>Repo: GET movie/{id}?append_to_response=videos
  Repo-->>VM: MovieDetail (termasuk videos)
  VM->>UC: invoke(detail.videos)
  UC-->>VM: Trailer? (YouTube saja)
  VM-->>UI: Content(detail, trailer)
  UI->>UI: LazyColumn: backdrop & info → overview → trailer → reviews
  Note over VM,UI: reviews = repository.getReviews(movieId).cachedIn(viewModelScope),<br/>dimuat terpisah dari detail
```

`SelectTrailerUseCase` hanya mempertimbangkan video dengan `site == "YouTube"`, lalu memilih dengan
urutan: `Trailer` resmi → `Trailer` apa pun → `Teaser`. Jika tidak ada, UI menampilkan
"No trailer available".

### 4.6 Jaringan & keamanan

Urutan interceptor di `createTmdbOkHttpClient()` (`core/network/TmdbHttp.kt`):

```mermaid
flowchart LR
  App["Retrofit call"] --> C["Chucker<br/>(debug; no-op di release)"]
  C --> K["ApiKeyInterceptor<br/>+ api_key"]
  K --> L["LanguageInterceptor<br/>+ language=en-US"]
  L --> Log["HttpLoggingInterceptor<br/>BASIC, api_key diredaksi<br/>(debug saja)"]
  Log --> Pin["CertificatePinner<br/>api.themoviedb.org"]
  Pin --> TMDB["TMDB API"]
```

| Aspek | Penerapan |
|---|---|
| API key | Hanya di `local.properties` → `BuildConfig.TMDB_API_KEY`. Satu-satunya pembaca: `ApiKeyInterceptor`, yang menambahkan query `api_key`. |
| Logging | Hanya build debug, level `BASIC`, `redactQueryParams("api_key")`. |
| Chucker | Dipasang **sebelum** `ApiKeyInterceptor` sehingga request yang direkam tidak berisi `api_key` (Chucker hanya bisa meredaksi header, tidak query). Dikunci oleh unit test di `TmdbHttpTest`. |
| Certificate pinning | Pin root CA Amazon (Root CA 1–4) dan Starfield Services Root CA G2 untuk `api.themoviedb.org`, di semua build type. Root CA dipilih karena sertifikat leaf/intermediate berganti dan akan memutus aplikasi yang sudah terpasang. Pin yang tidak cocok menggagalkan request — tidak ada bypass atau retry tanpa pinning. |
| Gambar | Coil memakai `OkHttpClient` terpisah tanpa pinner dan tanpa `ApiKeyInterceptor`, karena `image.tmdb.org` tidak di-pin dan tidak butuh key. Path gambar `null` → placeholder, tanpa request. |
| Backup | `allowBackup="false"` serta aturan `data_extraction_rules.xml` dan `backup_rules.xml` yang mengecualikan semua data (termasuk database Chucker di debug). |

> **Batasan:** API key tetap bisa diekstrak dari APK. Setup ini mengurangi kebocoran di source dan
> log, tetapi tidak membuat key sepenuhnya aman.

### 4.7 Error handling

Semua kegagalan dipetakan oleh `ErrorMapper` (`core/error/ErrorMapper.kt`) menjadi salah satu `AppError`,
lalu dibungkus `AppException` agar bisa dilempar dan dibawa `LoadResult.Error`. Exception mentah tidak
pernah sampai ke UI. `CancellationException` selalu dilempar ulang.

```mermaid
flowchart TD
  E["Throwable"] --> A{"AppException?"}
  A -- ya --> R0["error yang dibawa"]
  A -- tidak --> H{"HttpException?"}
  H -- ya --> C{"kode HTTP"}
  C -- 401 --> U["Unauthorized"]
  C -- 404 --> NF["NotFound"]
  C -- 429 --> RL["RateLimited"]
  C -- 500..599 --> S["Server"]
  C -- lainnya --> X["Unexpected"]
  H -- tidak --> T{"TLS gagal?<br/>(diri, suppressed, cause)"}
  T -- ya --> IC["InsecureConnection"]
  T -- tidak --> IO{"IOException?"}
  IO -- ya --> On{"ConnectivityChecker<br/>.isOnline()"}
  On -- ya --> CF["ConnectionFailed"]
  On -- tidak --> OF["Offline"]
  IO -- tidak --> X
```

TLS (`SSLPeerUnverifiedException`, `SSLHandshakeException`) diperiksa **sebelum** `IOException`
karena merupakan turunannya, dan tidak pernah dilaporkan sebagai offline. `IOException` saja tidak
berarti offline: konektivitas dicek setelah kegagalan.

| Kondisi | `AppError` | UI pada muatan pertama | Animasi |
|---|---|---|---|
| Gagal dan perangkat tanpa jaringan | `Offline` | "You're offline" + Retry | `anim_offline` |
| HTTP 500–599 | `Server` | "Internal server error" + Retry | `anim_server_error` |
| Pin tidak cocok / TLS gagal | `InsecureConnection` | "Secure connection failed" + Retry | `anim_generic_error` |
| Timeout / `IOException` lain saat online | `ConnectionFailed` | Halaman error umum + Retry | `anim_generic_error` |
| HTTP 401 | `Unauthorized` | Halaman error umum, tanpa detail key | `anim_generic_error` |
| HTTP 404 | `NotFound` | "Movie not found" + Back | `anim_empty` |
| HTTP 429 | `RateLimited` | "Too many requests, try again shortly" + Retry | `anim_generic_error` |
| Parsing / lainnya | `Unexpected` | Halaman error umum + Retry | `anim_generic_error` |

Pemetaan error → animasi, teks, dan aksi ada di `AppError.toStatePageContent()`
(`core/ui/StatePageContent.kt`).

Aturan tampilan:

- **Halaman error penuh hanya untuk muatan pertama tanpa konten.** Jika halaman 2 dan seterusnya
  gagal, daftar tetap tampil dan error inline + Retry muncul di bawah.
- Error review hanya tampil di bagian review; detail dan trailer tetap terlihat.
- Setiap daftar menangani loading, konten, kosong ("No movies found", "No reviews yet"),
  error muatan pertama, dan error append.
- Retry selalu aksi pengguna; tidak ada retry otomatis berulang.
- Animasi Lottie hanya untuk halaman penuh, dimuat dari `res/raw` (bekerja offline), dan berhenti
  di satu frame jika animasi sistem dimatikan.

### 4.8 State UI

```mermaid
flowchart LR
  VM["ViewModel"] -- "StateFlow&lt;UiState&gt;" --> Route["XxxRoute<br/>collectAsStateWithLifecycle()"]
  VM -- "Flow&lt;PagingData&gt;<br/>cachedIn(viewModelScope)" --> Route2["collectAsLazyPagingItems()"]
  Route --> Screen["XxxScreen (stateless)"]
  Route2 --> Screen
  Screen -- "event: klik, retry" --> VM
```

| ViewModel | `UiState` | Paging |
|---|---|---|
| `GenresViewModel` | `Loading`, `Content(genres)`, `Empty`, `Error(error)` | — |
| `MoviesViewModel` | `MoviesUiState(genreName)` (judul layar) | `movies` |
| `MovieDetailViewModel` | `Loading`, `Content(detail, trailer, trailerFailed)`, `Error(error)` | `reviews` |

Untuk daftar ber-paging, status loading/kosong/error dibaca dari `LoadState` (`refresh` untuk muatan
pertama, `append` untuk halaman berikutnya), bukan dari `UiState`. `retry()` di ViewModel mengabaikan
panggilan ganda selama muatan masih berjalan.

### 4.9 Trailer

`TrailerSection` (`presentation/detail/TrailerSection.kt`):

- `YouTubePlayerView` di dalam `AndroidView`, didaftarkan ke lifecycle layar.
- Video di-*cue* (`cueVideo`), bukan diputar otomatis.
- Origin bawaan library dipertahankan; mengubahnya bisa menyebabkan error pemutaran.
- Saat composable dilepas: observer dilepas, dan `release()` dipanggil hanya jika lifecycle belum
  `DESTROYED` (library sudah melepas dirinya sendiri saat `ON_DESTROY`).
- Jika pemutaran gagal, `onTrailerError()` menandai `trailerFailed`, dan UI menampilkan pesan serta
  tombol "Open in YouTube" (`https://www.youtube.com/watch?v=<key>`).

---

## 5. Testing & kualitas

Proyek hanya memakai unit test (`app/src/test`); UI test sengaja tidak dipakai. Layar diperiksa
manual di perangkat.

| Target | Yang diuji | File test |
|---|---|---|
| Mapper & pemilihan trailer | Field null, list kosong, urutan prioritas | `*MapperTest`, `SelectTrailerUseCaseTest` |
| `ErrorMapper` | Setiap baris tabel error, `CancellationException` | `ErrorMapperTest` |
| PagingSource | Halaman pertama/tengah/akhir, kosong, batas 500, duplikat, error, retry | `MoviePagingSourceTest`, `ReviewPagingSourceTest` |
| Repository | MockWebServer: sukses, 500, 404, 429, JSON rusak, tanpa koneksi; path & query | `MovieRepositoryImplTest` |
| Jaringan & pinning | `api_key` dan `language`, redaksi log, posisi Chucker, pin cocok/salah over TLS | `TmdbHttpTest` |
| State page | Error → animasi, teks, aksi | `StatePageContentTest` |
| ViewModel | Initial, sukses, error, retry (termasuk error/retry paging halaman 1 dan 2) | `GenresViewModelTest`, `MoviesViewModelTest`, `MovieDetailViewModelTest` |

Prinsip:

- Fake buatan tangan (`FakeMovieRepository`, `FakeTmdbApi`), tanpa library mocking.
- Assert pada hasil dan state, bukan pada fungsi yang dipanggil.
- `runTest` dengan dispatcher test yang di-inject; `MainDispatcherRule` mengganti `Dispatchers.Main`.
  Tanpa `Thread.sleep`, jaringan nyata, atau key asli (test memakai `"test-key"`).

Kualitas:

| Cek | Status terakhir |
|---|---|
| Unit test | 99 test, 0 gagal |
| Line coverage (Kover) | 87,5% (minimum 80%) |
| ktlint / detekt | 0 temuan |
| Android lint | 0 error, 1 warning (`AndroidGradlePluginVersion`, versi AGP sengaja dikunci) |

Pengecualian Kover yang diizinkan hanya: `BuildConfig`, `ComposableSingletons`, `MainActivity`,
`MovieApplication`, package `di` dan `core.ui.theme`, serta fungsi `@Composable`.

---

## 6. Keputusan desain (ADR)

**ADR-1 — Koin untuk DI**
- *Konteks:* proyek satu modul, tidak ingin KSP/kapt.
- *Keputusan:* Koin 4 dengan modul `app`, `network`, `data`, `presentation`.
- *Konsekuensi:* build lebih sederhana dan cepat; kesalahan wiring baru terlihat saat runtime, bukan
  saat compile.

**ADR-2 — Navigation 3 dengan route serializable**
- *Konteks:* back stack harus bertahan rotasi dan process death, ViewModel di-scope per layar.
- *Keputusan:* Navigation 3 + `lifecycle-viewmodel-navigation3`, route `@Serializable NavKey`.
- *Konsekuensi:* back stack berupa state biasa yang mudah dipahami; argumen route harus serializable.

**ADR-3 — Paging 3 tanpa cache lokal**
- *Konteks:* daftar film dan review ber-paging; offline cache di luar scope.
- *Keputusan:* `PagingSource` langsung ke jaringan, tanpa `RemoteMediator`/Room.
- *Konsekuensi:* implementasi sederhana; data dimuat ulang setiap layar dibuka dan tidak tersedia offline.

**ADR-4 — Pinning root CA, bukan leaf**
- *Konteks:* melindungi koneksi ke TMDB tanpa memutus aplikasi saat sertifikat diperbarui.
- *Keputusan:* pin root CA Amazon/Starfield untuk `api.themoviedb.org` saja.
- *Konsekuensi:* tahan rotasi sertifikat leaf; jika TMDB berganti CA, aplikasi harus diperbarui.
  Rantai sertifikat dicek ulang sebelum setiap rilis.

**ADR-5 — Chucker sebelum `ApiKeyInterceptor`**
- *Konteks:* Chucker merekam request di posisinya dan hanya bisa meredaksi header.
- *Keputusan:* tempatkan Chucker sebagai interceptor pertama.
- *Konsekuensi:* rekaman Chucker tidak berisi `api_key` maupun `language`; dijaga oleh unit test.

**ADR-6 — Hanya unit test**
- *Konteks:* UI test butuh perangkat dan lambat; emulator 16 KB tidak stabil untuk WebView.
- *Keputusan:* hapus UI test; logika diletakkan di ViewModel/mapper/paging yang diuji unit test,
  layar dicek manual.
- *Konsekuensi:* regresi tampilan (halaman Offline, Error 500, append error, navigasi) hanya
  terdeteksi lewat pengecekan manual.

**ADR-7 — Error terpusat lewat `AppError`**
- *Konteks:* UI butuh pesan yang konsisten dan tidak boleh melihat exception mentah.
- *Keputusan:* `ErrorMapper.call {}` di repository dan PagingSource; UI hanya mengenal `AppError`.
- *Konsekuensi:* satu tempat untuk aturan error; menambah jenis error berarti memperbarui mapper,
  `toStatePageContent()`, dan string.

---

## 7. Batasan & pengembangan lanjutan

Sengaja di luar scope: pencarian, favorit, login, offline cache atau Room, multi-module, bahasa
tambahan, layout khusus tablet, analytics, shrinking/obfuscation R8.

Risiko dan pekerjaan terbuka:

- API key bisa diekstrak dari APK.
- Pin sertifikat harus dicek ulang sebelum rilis; pergantian CA oleh TMDB memerlukan update aplikasi.
- Logo TMDB diambil dari Wikimedia Commons (konversi SVG resmi "blue_square_2"); sebaiknya
  dikonfirmasi dengan file resmi TMDB sebelum rilis.
- Signing config release belum ada.
- detekt 1.23.8 memakai API Gradle yang deprecated dan tidak akan jalan di Gradle 10.
- Tombol "Open in YouTube" belum terverifikasi di perangkat.

---

## 8. Verifikasi

File yang dibaca untuk dokumen ini:

- `AGENTS.md`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradle/gradle-daemon-jvm.properties`,
  `gradle/wrapper/gradle-wrapper.properties`
- `MovieApplication.kt`, `MainActivity.kt`, `di/*.kt`
- `core/network/TmdbHttp.kt`, `Interceptors.kt`, `ConnectivityChecker.kt`, `core/error/ErrorMapper.kt`,
  `core/error/AppError.kt`, `core/ui/StatePageContent.kt`
- `navigation/AppRoute.kt`, `navigation/AppNavDisplay.kt`
- `data/remote/TmdbApi.kt`, `data/paging/TmdbPagingSource.kt`, `data/paging/MoviePagingSource.kt`,
  `data/repository/MovieRepositoryImpl.kt`
- `domain/model/*.kt`, `domain/repository/MovieRepository.kt`, `domain/usecase/SelectTrailerUseCase.kt`
- `presentation/genres/GenresViewModel.kt`, `presentation/detail/MovieDetailViewModel.kt`,
  `presentation/detail/TrailerSection.kt`, potongan `MoviesScreen.kt`, `ReviewsSection.kt`,
  `MovieDetailScreen.kt`
- Daftar file test di `app/src/test/java/com/app/mymovie/`

Angka test, coverage, dan hasil lint berasal dari pengecekan terakhir proyek (99 test, 87,53%).

Belum diverifikasi:

- Tombol "Open in YouTube" saat pemutaran trailer gagal (belum pernah dipicu di perangkat).
- Back stack setelah process death di perangkat fisik (dijamin oleh desain route serializable,
  belum diuji manual).
- Tampilan pada font scale 200%.
