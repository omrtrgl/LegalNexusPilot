// Kayit: Programdaki bütün kayıtların ortak üst sınıfıdır (sınıf hiyerarşisinin en üstü).
// Görev, ajanda kaydı, müvekkil, kullanıcı gibi her kaydın benzersiz bir numarası (id) olur.
// Ortak alanı burada bir kez yazıp alt sınıflarda "extends Kayit" ile tekrar kullanırız.
public class Kayit {
    private int id; // Kaydın benzersiz numarası. private = dışarıdan doğrudan değiştirilemez (veri gizliliği)

    // Constructor: Kayıt oluşturulurken numarası verilir
    public Kayit(int id) {
        this.id = id;
    }

    // Numarayı okumak için getter metodu (değiştirmek için setter yok, numara sabit kalır)
    public int getId() {
        return id;
    }
}
