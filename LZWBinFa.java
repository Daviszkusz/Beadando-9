import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class LZWBinFa {

    // A beágyazott Csomopont osztály (C++-ban is class Csomopont volt)
    private class Csomopont {
        private char betu;
        private Csomopont balNulla;
        private Csomopont jobbEgy;

        public Csomopont(char b) {
            this.betu = b;
            this.balNulla = null;
            this.jobbEgy = null;
        }

        public Csomopont nullasGyermek() { return balNulla; }
        public Csomopont egyesGyermek() { return jobbEgy; }
        public void ujNullasGyermek(Csomopont gy) { balNulla = gy; }
        public void ujEgyesGyermek(Csomopont gy) { jobbEgy = gy; }
        public char getBetu() { return betu; }
    }

    private Csomopont gyoker;
    private Csomopont fa;
    private int melyseg, maxMelyseg, atlagosszeg, atlagdb;
    private double atlag, szorasosszeg, szoras;

    public LZWBinFa() {
        gyoker = new Csomopont('/');
        fa = gyoker;
    }

    // A C++ verzió "void operator<< (char b)" túlterhelése.
    // Mivel a Java nem támogatja az operátor túlterhelést, itt egy push() metódust használunk.
    public void push(char b) {
        if (b == '0') {
            if (fa.nullasGyermek() == null) {
                Csomopont uj = new Csomopont('0');
                fa.ujNullasGyermek(uj);
                fa = gyoker; // Visszaállunk a gyökérre
            } else {
                fa = fa.nullasGyermek(); // Rálépünk a gyermekre
            }
        } else {
            if (fa.egyesGyermek() == null) {
                Csomopont uj = new Csomopont('1');
                fa.ujEgyesGyermek(uj);
                fa = gyoker;
            } else {
                fa = fa.egyesGyermek();
            }
        }
    }

    // --- Kiíró és bejáró metódusok ---

    public void kiir(PrintWriter os) {
        melyseg = 0;
        _kiir(gyoker, os);
    }

    private void _kiir(Csomopont elem, PrintWriter os) {
        if (elem != null) {
            ++melyseg;
            _kiir(elem.egyesGyermek(), os);
            for (int i = 0; i < melyseg; ++i) {
                os.print("---");
            }
            os.println(elem.getBetu() + "(" + (melyseg - 1) + ")");
            _kiir(elem.nullasGyermek(), os);
            --melyseg;
        }
    }

    // --- Statisztikákat számoló metódusok ---

    public int getMelyseg() {
        melyseg = maxMelyseg = 0;
        rmelyseg(gyoker);
        return maxMelyseg - 1;
    }

    private void rmelyseg(Csomopont elem) {
        if (elem != null) {
            ++melyseg;
            if (melyseg > maxMelyseg) maxMelyseg = melyseg;
            rmelyseg(elem.egyesGyermek());
            rmelyseg(elem.nullasGyermek());
            --melyseg;
        }
    }

    public double getAtlag() {
        melyseg = atlagosszeg = atlagdb = 0;
        ratlag(gyoker);
        atlag = ((double) atlagosszeg) / atlagdb;
        return atlag;
    }

    private void ratlag(Csomopont elem) {
        if (elem != null) {
            ++melyseg;
            ratlag(elem.egyesGyermek());
            ratlag(elem.nullasGyermek());
            --melyseg;
            if (elem.egyesGyermek() == null && elem.nullasGyermek() == null) {
                ++atlagdb;
                atlagosszeg += melyseg;
            }
        }
    }

    public double getSzoras() {
        atlag = getAtlag();
        szorasosszeg = 0.0;
        melyseg = atlagdb = 0;
        rszoras(gyoker);

        if (atlagdb - 1 > 0) {
            szoras = Math.sqrt(szorasosszeg / (atlagdb - 1));
        } else {
            szoras = Math.sqrt(szorasosszeg);
        }
        return szoras;
    }

    private void rszoras(Csomopont elem) {
        if (elem != null) {
            ++melyseg;
            rszoras(elem.egyesGyermek());
            rszoras(elem.nullasGyermek());
            --melyseg;
            if (elem.egyesGyermek() == null && elem.nullasGyermek() == null) {
                ++atlagdb;
                szorasosszeg += ((melyseg - atlag) * (melyseg - atlag));
            }
        }
    }

    // --- Parancssori paraméterek és főprogram ---

    public static void usage() {
        System.out.println("Usage: java LZWBinFa in_file -o out_file");
    }

    public static void main(String[] args) {
        if (args.length != 3) {
            usage();
            System.exit(-1);
        }

        String inFile = args[0];
        if (!args[1].equals("-o")) {
            usage();
            System.exit(-2);
        }
        String outFile = args[2];

        // Fájlok megnyitása: FileInputStream a bináris olvasáshoz, PrintWriter a szöveges íráshoz
        try (FileInputStream beFile = new FileInputStream(inFile);
             PrintWriter kiFile = new PrintWriter(new FileWriter(outFile))) {

            LZWBinFa binFa = new LZWBinFa();
            int b;

            // Az első (vezető) sort átugorjuk a 0x0a (újsor) karakterig
            while ((b = beFile.read()) != -1) {
                if (b == 0x0a) break;
            }

            boolean kommentben = false;

            // Fájl érdemi részének olvasása bájtonként
            while ((b = beFile.read()) != -1) {

                if (b == 0x3e) { // '>' karakter
                    kommentben = true;
                    continue;
                }

                if (b == 0x0a) { // újsor
                    kommentben = false;
                    continue;
                }

                if (kommentben) continue;

                if (b == 0x4e) continue; // 'N' betű

                // A beolvasott bájt bitjeinek vizsgálata (balról jobbra)
                for (int i = 0; i < 8; ++i) {
                    if ((b & 0x80) != 0) {
                        binFa.push('1');
                    } else {
                        binFa.push('0');
                    }
                    b <<= 1;
                }
            }

            // Eredmények kiíratása
            binFa.kiir(kiFile);
            kiFile.println("depth = " + binFa.getMelyseg());
            kiFile.println("mean = " + binFa.getAtlag());
            kiFile.println("var = " + binFa.getSzoras());

        } catch (FileNotFoundException e) {
            System.out.println(inFile + " nem letezik...");
            usage();
            System.exit(-3);
        } catch (IOException e) {
            System.out.println("Hiba történt a fájlkezelés során: " + e.getMessage());
        }
    }
}
