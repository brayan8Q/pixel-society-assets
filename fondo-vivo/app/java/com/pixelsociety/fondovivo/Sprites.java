package com.pixelsociety.fondovivo;

/** Dibujitos hechos a mano, un caracter por pixel. */
final class Sprites {
    /** Cabezas peladas. s S d = piel, p P = diadema, c C = audifonos, b = ceja, e = ojo, n = nariz, m = boca, k = barba. */
    static final String[] NUCA = {
            "..........pppppp..........",
            "........ppPPPPPPpp........",
            ".......psSSSsssssspp......",
            "......psSSSSsssssssp......",
            "......sSSSSssssssssd......",
            ".....csSSSsssssssssdc.....",
            "....cCsSSssssssssssdCc....",
            "....cCssssssssssssddCc....",
            "....cCssssssssssssddCc....",
            "....cCssssssssssssddCc....",
            ".....csssssssssssdddc.....",
            "......ssssssssssdddd......",
            "......dssddddddddsdd......",
            ".......dssssssssddd.......",
            "........dsdddddddd........",
            ".........dssssssd........."};
    static final String[] CARA = {
            "....pppppppp....",
            "...pPPPPPPPPp...",
            "..psSSsssssssp..",
            "..psSSSssssssp..",
            "..sSSSsssssssd..",
            ".csSSssssssssdc.",
            "cCsbbbssssbbbdCc",
            "cCssssssssssssCc",
            "cCsseesssseesdCc",
            "cCsseesssseesdCc",
            ".csssssnnssssdc.",
            "..kssssnnssssk..",
            "..kkkkkkkkkkkk..",
            "..kkkkmmmmkkkk..",
            "...kkkkkkkkkk...",
            "....kkkkkkkk...."};
    static final String[] PERFIL = {
            ".....pppp.......",
            "...ssPPPPsss....",
            "..sSSsppsssss...",
            ".sSSSsppssssss..",
            ".sSSssppssssss..",
            ".sSsssppsssssss.",
            ".ssssccccssbbbs.",
            ".sssccCCccsssss.",
            ".sssccCCccssees.",
            ".dsscCCCCcsseesn",
            ".ddsccCCccssssnn",
            ".dddsccccsssssn.",
            "..dddsskkkkkkkk.",
            "...ddskkkkkkmmm.",
            "....ddkkkkkkkkk.",
            ".....dddkkkkkk.."};
    static final String[] CUERPO = {
            "........JkkkkkkkkJ........",
            "......JJJkkkkkkkkJJJ......",
            "....JJjJJJkkkkkkJJJjJJ....",
            "...JJjjjJJJJJJJJJJjjjjj...",
            "..JJjjjjjjJJJJJJjjjjjjjj..",
            "..Jjjjjjjjjkkkkjjjjjjjjj..",
            ".JJjjjjjjjjjjjjjjjjjjjjjk.",
            ".Jjjjjjjjjjjjjjjjjjjjjjjk.",
            ".Jjjjkjjjjjjjjjjjjjjkjjjk.",
            ".Jjjjkjjjjjjjjjjjjjjkjjjk.",
            "JJjjjkjjjjjjjjjjjjjjkjjjkk",
            "Jjjjkkjjjjjjjjjjjjjjkkjjjk",
            "Jjjjkkjjjjjjjjjjjjjjkkjjjk",
            "Jjjjk.jjjjjjjjjjjjjj.kjjjk",
            "Jjjjk.jjjjjjjjjjjjjj.kjjjk",
            "Jjjk..jjjjjjjjjjjjjj..kjjk",
            "Jjjk..jjjjjjjjjjjjjj..kjjk",
            "Jjjk..jjjjjjjjjjjjjj..kjjk",
            "jjjk..kjjjjjjjjjjjjk..kjjk",
            "jjjk..kkkkkkkkkkkkkk..kjjk",
            "jjk...tttttttttttttt...kjj",
            "sss..tttttttttttttttt..sss",
            "ssss.tttttttttttttttt.ssss"};
    static final String[] CORAZON = {
            ".xx.xx.",
            "xXxxxxx",
            "xxxxxxx",
            ".xxxxx.",
            "..xxx..",
            "...x..."};

    static final String[] GATO = {
            "...o........o...",
            "...oo......oo...",
            "...oio....oio...",
            "...oooddddooo...",
            "..ooooddddoooo..",
            "..oOooddddoooo..",
            "..oOoooooooooo..",
            "..oooooooooooo..",
            "...oooooooooo...",
            "....oooooooo....",
            "...oOodddddoo...",
            "..oOoooooooooo..",
            "..oOoodddddooo..",
            ".oOooooooooooood",
            ".oOoodddddddoood",
            ".oOooooooooooood",
            "oOoooddddddooood",
            "oOoooooooooooood",
            "oooooooooooooodd",
            ".wwooooooooowwd.",
            ".www.......www.."};
    /** Reemplaza los renglones 3..8 cuando el gato voltea a verte. */
    static final String[] GATO_CARA = {
            "...oooddddooo...",
            "..oooooddooooo..",
            "..ooeeooooeeoo..",
            "..ooexooooexoo..",
            "..ooowwnnwwooo..",
            "...oowwwwwwoo..."};
    static final String[] GATO_PARPADEO = {
            "...oooddddooo...",
            "..oooooddooooo..",
            "..oooooooooooo..",
            "..ooxxooooxxoo..",
            "..ooowwnnwwooo..",
            "...oowwwwwwoo..."};

    static final String[] PALMERA = {
            "....gg.ggg...",
            "..gGGgggGGg..",
            ".gGggGgGggGg.",
            "gGg.ggGgg.gGg",
            "gg.gGgtGgg.gg",
            "g.gG..t.gGg.g",
            "..g...t..g...",
            "......t......",
            "......tt.....",
            "......tt.....",
            "......Tt.....",
            "......tt.....",
            "......tt.....",
            "......Tt.....",
            "......tt.....",
            ".....Ttt.....",
            ".....ttt.....",
            ".....Ttt....."};

    static final String[] COCHE = {
            "...cccccc...",
            "..cvvcvvvc..",
            "ccccccccccch",
            "rccccccccccH",
            "..oo....oo.."};

    /** Letras de 5x7 para el letrero vertical. */
    static final String[][] LETRAS = {
            {"xxxx.", "x...x", "x...x", "xxxx.", "x....", "x....", "x...."},
            {"xxxxx", "..x..", "..x..", "..x..", "..x..", "..x..", "xxxxx"},
            {"x...x", "x...x", ".x.x.", "..x..", ".x.x.", "x...x", "x...x"},
            {"xxxxx", "x....", "x....", "xxxx.", "x....", "x....", "xxxxx"},
            {"x....", "x....", "x....", "x....", "x....", "x....", "xxxxx"}};

    /** Digitos de 3x5 para la pantalla que da la hora; el 10 son los dos puntos. */
    static final String[] DIGITOS = {
            "xxxx.xx.xx.xxxx", ".x.xx..x..x.xxx", "xxx..xxxxx..xxx", "xxx..xxxx..xxxx",
            "x.xx.xxxx..x..x", "xxxx..xxx..xxxx", "xxxx..xxxx.xxxx", "xxx..x.x..x..x.",
            "xxxx.xxxxx.xxxx", "xxxx.xxxx..xxxx", "....x.....x...."};

    /** Simbolos 7x7 de la tragamonedas: siete, cereza, diamante, campana. */
    static final String[][] SIMBOLOS = {
            {"xxxxxxx", "xxxxxxx", "....xx.", "...xx..", "..xx...", "..xx...", "..xx..."},
            {"....gg.", "...g.g.", "..g..g.", ".xx..g.", "xxxxxx.", "xxxxxxx", ".xx.xx."},
            {"...c...", "..ccc..", ".ccccc.", "ccccccc", ".ccccc.", "..ccc..", "...c..."},
            {"...y...", "..yyy..", ".yyyyy.", ".yyyyy.", ".yyyyy.", "yyyyyyy", "...y..."}};

    private Sprites() {}
}
