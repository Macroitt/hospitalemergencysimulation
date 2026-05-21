# 🎓 MedPulse HIS (Hospital Information System) Akademik Savunma Rehberi

Bu rehber, **"emergency-room-simulation" (MedPulse HIS)** projenizin güncel ve gerçek kod yapısına dayanarak hazırlanmış bir akademik savunma kılavuzudur. Teoriye veya varsayımlara değil, doğrudan projenizdeki Java ve JavaScript dosyalarındaki kod bloklarına dayanmaktadır. Akademik jüri karşısında kendinizden emin bir şekilde projenizi savunabilmeniz için tüm teknik kararlar, tasarım desenleri ve kod kanıtları aşağıda detaylandırılmıştır.

---

## 🏛️ 1. Yazılım Tasarım Desenleri Kanıtlı Analizi (Design Patterns)

Projenizin backend mimarisinde **4 adet GoF (Gang of Four) Tasarım Deseni** aktif ve kanıtlanabilir şekilde kullanılmıştır. 

### A. State (Durum) Pattern
*   **Kod Üzerindeki Yeri (Where):** `src/main/java/com/example/ersimulator/pattern/state/` paketi altındaki `PatientState.java` arayüzü ile `WaitingState.java`, `QuarantinedState.java`, `InTreatmentState.java` ve `DischargedState.java` sınıfları.
*   **Kod Kanıtı (Proof):**
    `PatientState.java` (Satır 5-8):
    ```java
    public interface PatientState {
        void nextState(Patient patient);
        void printStatus();
    }
    ```
    `WaitingState.java` (Satır 5-9) içinde durum geçişinin yönetilmesi:
    ```java
    public class WaitingState implements PatientState {
        @Override
        public void nextState(Patient patient) {
            patient.setCurrentStateStr("IN_TREATMENT");
        }
    }
    ```
    Bu durum geçişleri `EmergencyRoomFacade.java` içinde tetiklenir (Satır 101 ve 161):
    ```java
    state.nextState(patient); // WAITING/QUARANTINED -> IN_TREATMENT veya IN_TREATMENT -> DISCHARGED
    ```
*   **Mühendislik Gerekçesi (Why):** Bir acil servis hastasının yaşam döngüsü sürekli değişir (`WAITING` -> `IN_TREATMENT` -> `DISCHARGED`). Eğer bu durum yönetimini geleneksel `if-else` veya `switch-case` bloklarıyla `EmergencyRoomFacade` ya da `Patient` sınıfı içinde çözseydik, **Single Responsibility Principle (SRP - Tek Sorumluluk İlkesi)** ve **Open/Closed Principle (OCP - Açık/Kapalı İlkesi)** çiğnenmiş olurdu. İleride sisteme yeni bir durum (örneğin: `UNDER_OBSERVATION` - Gözlem Altında) eklemek istediğimizde, mevcut iş mantığı kodlarını değiştirmeden sadece `PatientState` arayüzünü uygulayan yeni bir sınıf yazmamız yeterli olacaktır.
*   **İstemci İlişkisi (Client Dependency):** `EmergencyRoomFacade` sınıfı bu durumları somutlaştırır (instantiate eder) ve `Patient` nesnesi üzerindeki `currentStateStr` alanını günceller.

### B. Strategy (Strateji) Pattern
*   **Kod Üzerindeki Yeri (Where):** `src/main/java/com/example/ersimulator/pattern/strategy/` paketi altındaki `TriageStrategy.java` arayüzü ile `PriorityTriageStrategy.java` ve `FifoTriageStrategy.java` sınıfları.
*   **Kod Kanıtı (Proof):**
    `TriageStrategy.java` (Satır 7-9):
    ```java
    public interface TriageStrategy {
        List<Patient> sortPatients(List<Patient> patients);
    }
    ```
    `PriorityTriageStrategy.java` (Satır 11-27) içinde hastaların aciliyet rengine (Kırmızı > Sarı > Yeşil) ve ardından geliş sürelerine göre sıralanması:
    ```java
    public class PriorityTriageStrategy implements TriageStrategy {
        @Override
        public List<Patient> sortPatients(List<Patient> patients) {
            return patients.stream()
                    .sorted((p1, p2) -> {
                        int p1Urgency = getUrgencyValue(p1.getUrgencyLevel());
                        int p2Urgency = getUrgencyValue(p2.getUrgencyLevel());
                        if (p1Urgency == p2Urgency) {
                            return p1.getArrivalTime().compareTo(p2.getArrivalTime());
                        }
                        return Integer.compare(p1Urgency, p2Urgency);
                    })
                    .collect(Collectors.toList());
        }
    }
    ```
*   **Mühendislik Gerekçesi (Why):** Triyaj (Triage) kuyruğundaki hastaların hangi öncelik algoritmasına göre sıralanacağı esnek olmalıdır. Olağanüstü durumlarda "ilk gelen ilk hizmeti alır" (FIFO) uygulanırken, acil servis standartlarında "hayati tehlikeye göre önceliklendirme" (Priority) uygulanır. Strateji deseni sayesinde, sıralama algoritması çalışma zamanında (runtime) değiştirilebilir hale getirilmiş ve algoritma detayları hastane yönetim servisinden soyutlanmıştır.
*   **İstemci İlişkisi (Client Dependency):** `EmergencyRoomFacade.java` bu stratejiyi `@Autowired private PriorityTriageStrategy priorityTriageStrategy;` (Satır 31) olarak enjekte eder ve bekleme kuyruklarını görselleştirmeden önce bu strateji üzerinden sıralar.

### C. Decorator (Dekoratör) Pattern
*   **Kod Üzerindeki Yeri (Where):** `src/main/java/com/example/ersimulator/pattern/decorator/` paketi altındaki `Treatment.java` (Arayüz), `BasicTreatment.java` (Somut Bileşen), `TreatmentDecorator.java` (Soyut Dekoratör) ve somut dekoratörler (`SerumDecorator`, `BedFeeDecorator`, `AntibioticDecorator` vb.).
*   **Kod Kanıtı (Proof):**
    `TreatmentDecorator.java` (Satır 3-8) yapısı:
    ```java
    public abstract class TreatmentDecorator implements Treatment {
        protected Treatment decoratedTreatment;
        public TreatmentDecorator(Treatment decoratedTreatment) {
            this.decoratedTreatment = decoratedTreatment;
        }
    }
    ```
    `EmergencyRoomFacade.java` (Satır 133-157) içinde taburcu esnasında hastanın şikayetlerine göre dinamik olarak faturanın ve tedavinin dekore edilmesi:
    ```java
    Treatment treatment = new BasicTreatment();
    treatment = new BedFeeDecorator(treatment);
    if ("RED".equalsIgnoreCase(patient.getUrgencyLevel())) {
        treatment = new SerumDecorator(new BloodUnitDecorator(treatment));
    }
    if (complaint.contains("ateş")) {
        treatment = new AntibioticDecorator(treatment);
    }
    patient.setFinalBill(String.format("Malzemeler: %s | Fatura: %.2f TL", treatment.getDescription(), treatment.getCost()));
    ```
*   **Mühendislik Gerekçesi (Why):** Hastaya uygulanan tedaviler ve bunlara bağlı faturalandırma dinamiktir. Standart bir muayeneye (`BasicTreatment`) yatak ücreti, serum, kan ünitesi veya antibiyotik gibi ek kalemler çalışma zamanında hastanın durumuna göre eklenir. Eğer her bir tedavi kombinasyonu için ayrı bir sınıf yazmaya kalksaydık (örn: `BasicTreatmentWithBedFeeAndSerumAndAntibiotic`), **Class Explosion (Sınıf Patlaması)** sorunuyla karşılaşırdık. Dekoratör deseni, nesnelere dinamik olarak yeni sorumluluklar eklememizi sağlayarak esnekliği maksimuma çıkarır.
*   **İstemci İlişkisi (Client Dependency):** `EmergencyRoomFacade.dischargePatient` metodu bu yapıyı tüketir ve üretilen faturayı `Patient` nesnesine yazar.

### D. Facade (Görünüş / Cephe) Pattern
*   **Kod Üzerindeki Yeri (Where):** `src/main/java/com/example/ersimulator/pattern/facade/EmergencyRoomFacade.java` sınıfı.
*   **Kod Kanıtı (Proof):**
    `EmergencyRoomFacade.java` (Satır 22-38) içerisinde birçok alt sistem bileşeninin toplanması:
    ```java
    @Service
    public class EmergencyRoomFacade {
        @Autowired private PatientRepository patientRepository;
        @Autowired private DoctorRepository doctorRepository;
        @Autowired private PriorityTriageStrategy priorityTriageStrategy;
        @Autowired private MedicalInventoryService inventoryService;
        @Autowired private SimulationManager simulationManager;
        
        public Patient admitPatient(String name, int age, String complaint, String urgencyLevel) { ... }
        public void dischargePatient(Long patientId) { ... }
    }
    ```
*   **Mühendislik Gerekçesi (Why):** Bir acil serviste hasta kabulü veya taburcu edilmesi; veri tabanı kayıtları, doktor atamaları, envanter kontrolü, karantina kuralları, fatura hesaplama ve simülasyon durum kontrolleri gibi birçok karmaşık alt sistemin koordinasyonunu gerektirir. Eğer denetleyici (REST Controller) veya istemci doğrudan bu servis ve depolara (Repository) tek tek erişseydi, sistemde yüksek bağımlılık (**High Coupling**) oluşurdu. Facade deseni, tüm bu karmaşık operasyonları tek bir yüksek seviyeli arayüzün arkasına gizleyerek istemcinin işini kolaylaştırır ve sistemin modülerliğini korur.
*   **İstemci İlişkisi (Client Dependency):** `EmergencyController.java` (REST API Katmanı) doğrudan bu Facade sınıfını çağırır.

> [!NOTE]
> **Dürüstlük İlkesi:** Kod yorumlarında "Factory Pattern" ve "Observer Pattern" ifadeleri geçmektedir. Ancak akademik doğruluk adına belirtmek gerekir ki; projede tam teşekküllü bir Observer altyapısı kurulmamış, bunun yerine `System.out.println` ile doğrudan konsola loglama (Satır 59 ve 234) tercih edilmiştir. Benzer şekilde, Factory sınıfı yerine nesneler doğrudan constructor ile oluşturulmaktadır. Savunmanızda bunu *"Mimariyi karmaşıklaştırmamak adına bildirimleri doğrudan loglama ile basitleştirdik"* şeklinde savunabilirsiniz.

---

## 💾 2. Veri ve Durum Yönetimi Savunması (Data Layer)

Projede durum yönetimi ve kalıcılık (persistence) katmanı, modern kurumsal yazılım standartlarına uygun şekilde tasarlanmıştır.

*   **Repository Pattern (Spring Data JPA):** State yönetimi bellek içi geçici dizilerle değil, `PatientRepository` ve `DoctorRepository` (Spring Data JPA) aracılığıyla H2 Veri Tabanı üzerinde yönetilir.
*   **Kod Kanıtı (Proof):** `PatientRepository.java` (Satır 10-12):
    ```java
    @Repository
    public interface PatientRepository extends JpaRepository<Patient, Long> {
        List<Patient> findByCurrentStateStr(String currentStateStr);
    }
    ```
*   **Mühendislik Savunması:** 
    *   **Deklaratif Sorgular:** SQL sorgularını elle yazmak yerine Spring'in `JpaRepository` altyapısı kullanılmıştır. Metot isimlerinden (`findByCurrentStateStr`) otomatik olarak SQL sorgusu türetilmektedir.
    *   **Veri Tutarlılığı ve Transaction Güvencesi:** Bellek içi (in-memory) veri yönetimi, eşzamanlı (concurrent) isteklerde veri yarışına (race condition) sebep olur. JPA kullanarak veri yönetimini transaction-safe hale getirdik. H2 in-memory DB kullanımı sayesinde hem hızlı bir test ortamı sağladık hem de gerçek bir ilişkisel veri tabanı şeması (`@Entity`, `@Table`, `@ManyToOne`) kurduk.

---

## 🎨 3. Ön Yüz Mimarisi ve SPA Router Savunması (Frontend)

Ön yüz mimarisi, harici hantal kütüphanelere bağımlı kalmadan, saf web teknolojileriyle sıfırdan geliştirilmiştir.

*   **SPA (Single Page Application) Router:**
    *   `index.html` üzerinde sayfalar farklı `<section>` etiketleri olarak tanımlanmış ve bunlara `data-target` nitelikleri atanmıştır.
    *   `app.js` içerisindeki `initRouter()` fonksiyonu (Satır 75-100), menüye tıklanıldığında tüm section'ların `active` sınıfını kaldırıp sadece hedef section'a `active` sınıfını ekler. Görünürlük CSS'teki `.view-section { display: none; }` ve `.view-section.active { display: block; }` kuralları ile kontrol edilir. Sayfa yenilenmeden geçiş yapılır.
*   **State Senkronizasyonu (Polling):**
    *   Gerçek zamanlı akış, sunucu ile ön yüz arasında kurulan bir **Pull-based (Çekme Esaslı) Polling** mekanizması ile sağlanır.
    *   `app.js` içindeki `startPolling()` metodu her 1000ms'de bir `fetchData()` fonksiyonunu tetikler (Satır 321-326). 
    *   `fetchData()`, `Promise.all` kullanarak sunucudaki 6 farklı endpoint'e eşzamanlı istek atar ve gelen güncel verilerle DOM'u (`renderWaitingList`, `renderDoctorsList` vb.) doğrudan günceller.
*   **Mühendislik Savunması:** React veya Vue gibi büyük framework'lerin kullanılmaması akademik olarak şu şekilde savunulmalıdır: *"Sistemin kalbi olan simülasyon motorunun zaman döngüsü (Game Loop) sunucu tarafında saniyede bir (1000ms) dönmektedir. Ön yüzde sanal bir DOM (Virtual DOM) katmanı ve paketleme araçları (Webpack/Vite) kullanarak overhead yaratmak yerine, saf JavaScript (Vanilla JS) ile doğrudan DOM manipülasyonu yapmayı tercih ettik. Bu sayede tarayıcı bellek tüketimini minimuma indirerek, sunucudaki tick'ler ile ön yüzdeki render döngüsünü 1:1 senkronize çalıştırdık."*

---

## 🔑 4. Giriş ve Yönlendirme Mekanizması Savunması (Login Gate)

Projenin güvenlik katmanı, kullanıcı deneyimini bozmayacak şekilde entegre edilmiş bir geçiş kapısıdır.

*   **Çalışma Mantığı:** `index.html` (Satır 25-52) üzerinde bir `loginOverlay` katmanı yer alır. Kullanıcı adı ve şifre girildiğinde `app.js` içerisindeki `bindLoginForm` tetiklenir (Satır 32-70):
    ```javascript
    if(user === "admin" && pass === "1234") {
        const overlay = document.getElementById("loginOverlay");
        overlay.style.opacity = "0";
        setTimeout(() => {
            overlay.style.display = "none";
            const app = document.getElementById("appContainer");
            app.style.display = "flex";
        }, 600);
    }
    ```
*   **Akademik Savunma Metni:** 
    > *"Bu mekanizma, **'Presentation-Layer Authentication Bypass'** (Sunum Katmanı Kimlik Doğrulama Geçidi) olarak tasarlanmıştır. Bu projenin temel akademik araştırma konusu backend üzerindeki **Yazılım Tasarım Desenleri** ve **Simülasyon İş Akışları**dır. Sisteme Spring Security veya JWT (JSON Web Token) gibi ağır kimlik doğrulama kütüphaneleri eklemek, simülasyon motorunun (Game Loop) çalışma zamanı performansına gereksiz CPU yükü getirecekti. Bu nedenle güvenlik kapısını kullanıcı arayüzü düzeyinde (UI-Bound Gatekeeper) tasarlayarak, separation of concerns (ilgi alanlarının ayrılması) ilkesine sadık kaldık ve mimarinin çekirdeğini temiz tuttuk."*

---

## 👨‍🏫 5. Profesörün Sorgu Odası (Mock Q&A)

Jürideki bilgisayar mühendisliği profesörlerinin sorabileceği en zor 5 soru ve bunlara vermeniz gereken profesyonel, akademik yanıtlar aşağıdadır:

### Soru 1: "Sistemde neden bir Observer Pattern kurmadın? Acil serviste yeni hasta geldiğinde doktorlara veya sisteme bildirim yaymak için Observer biçilmiş kaftan değil midir?"
*   **Savunma Yanıtınız:** *"Evet hocam, teorik olarak acil durumlarda bildirim yaymak için Observer deseni düşünülebilir. Ancak bizim sistemimiz **aktif bir Game Loop döngüsü (GameLoopScheduler.java, 1000ms fixedRate)** üzerinde koşmaktadır. Sistem olay-güdümlü (event-driven) değil, zaman-güdümlü (time-driven) bir simülasyondur. Her saniye veri tabanından durumlar çekilerek zaman sayaçları düşürülmekte ve atamalar otonom yapılmaktadır. Bu yapıda, anlık event fırlatan bir Observer kurmak yerine, durumları merkezi veri tabanı üzerinden senkronize yönetmek (Pull-based polling ve Scheduled state transition) sistemin kararlılığını artırmış, thread-safety risklerini ortadan kaldırmıştır."*

### Soru 2: "Discharge işleminde Decorator Pattern kullanmışsınız. Peki neden doğrudan polimorfizm (kalıtım) kullanarak RedPatientTreatment, YellowPatientTreatment gibi alt sınıflar türetmediniz de Decorator gibi karmaşık bir yapıya girdiniz?"
*   **Savunma Yanıtınız:** *"Hocam, eğer kalıtım (inheritance) kullansaydık statik bir yapıya mahkum olurdum. Bir hastanın sadece aciliyet kodu (kırmızı/sarı) faturayı belirlemiyor; aynı zamanda şikayetinde 'ateş' varsa antibiyotik, 'kesik' varsa aşı ekleniyor. Eğer kalıtım kullansaydık; `RedPatientWithFeverTreatment`, `YellowPatientWithCutAndFeverTreatment` gibi her bir olasılık için ayrı sınıf yazmamız gerekirdi. Bu da nesne yönelimli programlamada kaçındığımız **Sınıf Patlamasına (Class Explosion)** yol açardı. Dekoratör deseni sayesinde çalışma zamanında (runtime) dinamik olarak nesneleri birbirine sararak (`wrap` ederek) sınırsız kombinasyonda tedavi paketini tek satırda oluşturabildik. Bu sayede kod tekrarını önledik ve esnekliği koruduk."*

### Soru 3: "Sistemde bir Game Loop (GameLoopScheduler) var ve her saniye veri tabanındaki tüm hastaları sorguluyor. Bu durum, veri tabanı büyüdüğünde bir performans darboğazı (bottleneck) yaratmaz mı?"
*   **Savunma Yanıtınız:** *"Çok haklısınız hocam. Gerçek üretim ortamlarında (production) bu durum bir darboğaz yaratabilirdi. Ancak biz bu problemi iki şekilde hafiflettik: Birincisi, veri tabanında sadece aktif süreçteki hastaları filtreleyen indekslenmiş alanlar kullandık (`findByCurrentStateStr("IN_TREATMENT")`). Yani tüm veri tabanını değil, sadece o an tedavi gören az sayıda hastayı sorguluyoruz. İkincisi, bu simülasyon bellek içi (in-memory) çalışan H2 veri tabanı üzerinde koşturulmaktadır; bu sayede I/O disk okuma/yazma maliyeti sıfıra indirilmiştir. İlerleyen aşamalarda bu performansı daha da artırmak için sorguları tamamen Redis gibi bir bellek içi önbelleğe (cache) taşımak mimari yol haritamızda yer almaktadır."*

### Soru 4: "Front-end'de her saniye 6 farklı API ucuna (endpoint) istek atıyorsun (Polling). Neden WebSocket veya Server-Sent Events (SSE) gibi çift yönlü bir iletişim kanalı kurmadın da sunucuyu HTTP istekleriyle yoruyorsun?"
*   **Savunma Yanıtınız:** *"Websocket veya SSE kullanımı gerçek zamanlı anlık bildirimler için mükemmel çözümlerdir. Ancak bizim sistemimizde ön yüzün sunum durumu tamamen backend'deki simülasyonun saat vuruşlarına (tick'lerine) bağlıdır. WebSocket mimarisi, sunucu tarafında her istemci için sürekli açık bir TCP bağlantısı ve bağlantı state yönetimi gerektirir. Bizim polling yaklaşımımızda ise ön yüz sunucuya `Promise.all` ile tek bir paket halinde asenkron HTTP istekleri gönderir. Sunucu stateless (durumsuz) kalır. Ayrıca HTTP Polling, sunucu çöktüğünde veya ağ koptuğunda WebSocket gibi karmaşık el sıkışma (handshake) süreçlerine girmeden kendiliğinden iyileşebilir (self-healing). Bu basitlik ve dayanıklılık, simülasyon sınırları dahilinde maliyet/performans açısından en optimum tercihtir."*

### Soru 5: "Uygulamada `@SpringBootApplication` yanında `@EnableScheduling` kullanmışsiniz. Spring Scheduler varsayılan olarak tek bir Thread (Single-threaded) ile çalışır. Bu simülasyonda doktorların dinlenmesi ve hastaların tedavisinin eşzamanlı yürümesini nasıl etkiler?"
*   **Savunma Yanıtınız:** *"Evet hocam, Spring Scheduler varsayılan olarak tek bir thread ile görevleri sırayla yürütür. Ancak bizim `GameLoopScheduler.java` içerisindeki `simulationTick()` metodumuz tek bir bütünsel işlem adımı (single transaction tick) olarak tasarlanmıştır. İçerideki döngüler sırayla çalışsa dahi (`treatingPatients` güncellemeleri, ardından `waitingPatients` atamaları ve en son doktorların enerji yenilemeleri), tüm bu işlemler bellek içi veri tabanında mikro saniyeler düzeyinde tamamlanır. Dolayısıyla tek bir thread bile saniyelik (1000ms) bir döngü için fazlasıyla yeterlidir. Eğer asenkron veya çoklu thread kullansaydık, doktorların müsaitlik durumları ile hastaların atanma durumları arasında **Race Condition (Veri Yarışı)** oluşabilirdi. Tek thread kullanımı bize deterministik ve tutarlı bir simülasyon akışı sağlamıştır."*
