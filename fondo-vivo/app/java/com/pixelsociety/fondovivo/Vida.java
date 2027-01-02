package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.List;

/**
 * El director: decide que hace el personaje y el gato, y los actua.
 *
 * Cada actividad es una lista de tramos (voltear, pararse, caminar, saludar...) que siempre empieza y termina con el
 * personaje sentado en su lugar, asi que se pueden encadenar en cualquier orden.
 */
final class Vida {
    // actividades
    static final int DESCANSAR = 0, SALUDAR = 1, TOMAR = 2, ACARICIAR = 3, DORMIR = 4, BAILAR = 5, PASEAR = 6, LANZAR = 7,
            CAFE = 8, JUGAR = 9, REGAR = 10, ESQUIAR = 11, FESTEJAR = 12, ESTIRARSE = 13;
    private static final int ACTIVIDADES = 14;

    // tramos
    private static final int SENTADO = 0, VOLTEA = 1, SALUDA = 2, VUELVE = 3, SE_PARA = 4, SE_SIENTA = 5, CAMINA = 6, MIRA = 7, BAILA = 8,
            BAJA = 9, SUBE = 10, FUERA = 11, JUEGA = 12, RIEGA = 13, TOMA = 14, ACARICIA = 15, DUERME = 16, LANZA = 17, SE_AVIENTA = 18,
            ESQUIA = 19, REGRESA = 20, FESTEJA = 21, ESTIRA = 22, GANA = 23;
    private static final double RAPIDEZ = 27;
    private static final double BAJADA = 2.2;

    private static final class Tramo {
        final int tipo;
        final double dura, x0, x1;
        final boolean abajo, taza;

        Tramo(int tipo, double dura, double x0, double x1, boolean abajo, boolean taza) {
            this.tipo = tipo;
            this.dura = dura;
            this.x0 = x0;
            this.x1 = x1;
            this.abajo = abajo;
            this.taza = taza;
        }
    }

    private final Mundo m;
    final Muneco muneco;
    private final int k;
    private final double casaX, casaY, pisoY, gatoX, tazaX;

    private List<Tramo> tramos = new ArrayList<Tramo>();
    private int actividad = DESCANSAR, anterior = -1, numero;
    private double inicio, fin, repite;
    private double xArma;
    private boolean abajoArma, tazaArma;
    private int pedida = -1;
    private double pedidaEn = -99;
    /** Hacia donde va lo que avienta. */
    private double blancoX, blancoY;
    private boolean blancoFijo;

    // estado del cuadro
    private Tramo tr;
    private double e, px;
    private double gx;
    private int gatoModo;
    private double gatoE, gatoDura, antes = -99, andado;
    private boolean gatoCamina, gatoIzq;

    Vida(Mundo m, int k, double casaX, double casaY, double pisoY, double gatoX, double tazaX) {
        this.m = m;
        this.k = k;
        this.casaX = casaX;
        this.casaY = casaY;
        this.pisoY = pisoY;
        this.gatoX = gatoX;
        this.tazaX = tazaX;
        muneco = new Muneco(k);
        empieza(DESCANSAR, 0);
    }

    private boolean montana() {
        return k == 2;
    }

    // ---------------------------------------------------------------- guion

    /** Actividades fijas que llenan un ciclo exacto: para los videos. */
    void guion(int[] lista, double ciclo) {
        tramos = new ArrayList<Tramo>();
        xArma = casaX;
        double suma = 0;
        for (int i = 0; i < lista.length; i++) arma(lista[i], i);
        for (int i = 0; i < tramos.size(); i++) suma += tramos.get(i).dura;
        if (suma > ciclo + 1e-6) throw new IllegalArgumentException("el guion dura " + suma);
        pon(SENTADO, ciclo - suma);
        actividad = lista[0];
        inicio = 0;
        repite = ciclo;
        fin = Double.MAX_VALUE;
    }

    private void empieza(int cual, double cuando) {
        anterior = actividad;
        actividad = cual;
        inicio = cuando;
        numero++;
        tramos = new ArrayList<Tramo>();
        xArma = casaX;
        abajoArma = tazaArma = false;
        arma(cual, numero);
        fin = cuando;
        for (int i = 0; i < tramos.size(); i++) fin += tramos.get(i).dura;
        gatoModo = Lienzo.azar(numero, 5, 77) < (m.corrido > 0 && m.noche() > .9 ? .45 : .15) ? 2 : Lienzo.azar(numero, 6, 77) < .35 ? 1 : 0;
    }

    private void pon(int tipo, double dura) {
        tramos.add(new Tramo(tipo, dura, xArma, xArma, abajoArma, tazaArma));
    }

    private void camina(double x) {
        tramos.add(new Tramo(CAMINA, Math.abs(x - xArma) / k / RAPIDEZ, xArma, x, abajoArma, tazaArma));
        xArma = x;
    }

    private void bajate() {
        pon(VOLTEA, .45);
        pon(BAJA, .65);
        abajoArma = true;
    }

    private void subete() {
        camina(casaX);
        pon(SUBE, .7);
        abajoArma = false;
        pon(VUELVE, .45);
    }

    private void arma(int cual, int semilla) {
        double r = Lienzo.azar(semilla, 1, 78);
        switch (cual) {
            case DESCANSAR: pon(SENTADO, 4 + r * 5); break;
            case SALUDAR: pon(VOLTEA, .45); pon(SALUDA, 3.2); pon(VUELVE, .45); pon(SENTADO, .6); break;
            case TOMAR: pon(TOMA, 4.4); pon(SENTADO, .8); break;
            case ACARICIAR: pon(ACARICIA, 7); pon(SENTADO, .5); break;
            case DORMIR: pon(DUERME, 12 + r * 10); pon(SENTADO, .5); break;
            case BAILAR: pon(SE_PARA, .6); pon(BAILA, 6.25); pon(SE_SIENTA, .6); pon(SENTADO, .6); break;
            case PASEAR:
                pon(SE_PARA, .6);
                camina(casaX + (montana() ? 148 : 76));
                pon(MIRA, 2.6);
                camina(casaX);
                pon(SE_SIENTA, .6);
                break;
            case LANZAR: pon(LANZA, 3.1); pon(SENTADO, .6); break;
            case CAFE:
                bajate();
                tazaArma = true;
                camina(montana() ? 10 : -22);
                pon(FUERA, 2.5);
                subete();
                tazaArma = false;
                pon(SENTADO, .6);
                break;
            case JUGAR: bajate(); camina(180); pon(JUEGA, 6.5); pon(GANA, 1.6); subete(); break;
            case REGAR: bajate(); camina(77); pon(RIEGA, 4); subete(); break;
            case ESQUIAR: pon(SE_AVIENTA, .55); pon(ESQUIA, BAJADA + 9.4); pon(REGRESA, .7); pon(SENTADO, .8); break;
            case FESTEJAR: pon(FESTEJA, 2); pon(SENTADO, 1); break;
            default: pon(SE_PARA, .6); pon(ESTIRA, 2.6); pon(SE_SIENTA, .6); pon(SENTADO, .5); break;
        }
    }

    private int elige(double hora) {
        boolean madrugada = hora < 6 || hora >= 23.5, dia = hora >= 7 && hora < 20;
        double[] p = new double[ACTIVIDADES];
        p[SALUDAR] = 1.6;
        p[TOMAR] = 1.6;
        p[ACARICIAR] = 1.8;
        p[DORMIR] = madrugada ? 7 : .2;
        p[BAILAR] = madrugada ? .4 : 1.8;
        p[PASEAR] = 2.6;
        p[LANZAR] = 1.6;
        p[CAFE] = hora >= 6 && hora < 11 ? 1.8 : .8;
        p[ESTIRARSE] = hora >= 5 && hora < 9 ? 2.4 : .6;
        if (montana()) p[ESQUIAR] = dia ? 3.4 : 1;
        else {
            p[JUGAR] = 2.2;
            p[REGAR] = dia ? 1.6 : .5;
        }
        if (m.pila < .15 && !m.cargando) p[DORMIR] += 6;
        p[anterior < 0 ? DESCANSAR : anterior] = 0;
        double suma = 0;
        for (int i = 0; i < p.length; i++) suma += p[i];
        double r = Lienzo.azar(numero, (int) (hora * 60), 79) * suma;
        for (int i = 0; i < p.length; i++) {
            r -= p[i];
            if (r < 0) return i;
        }
        return SALUDAR;
    }

    /** Te acaba de ver: casi la mitad de las veces te saluda; si no, te lo encuentras haciendo algo. */
    void teVe(double ahora, double hora) {
        if (repite > 0) return;
        empieza(Lienzo.azar(numero, (int) (ahora * 10), 80) < .45 ? SALUDAR : elige(hora), ahora);
    }

    /** Lo interrumpe si esta sentado tranquilo; si anda ocupado, lo hace al terminar. */
    void pide(int cual, double ahora) {
        if (repite > 0) return;
        if (libre()) empieza(cual, ahora);
        else if (cual != FESTEJAR) {
            pedida = cual;
            pedidaEn = ahora;
        }
    }

    private boolean libre() {
        return tr == null || tr.tipo == SENTADO;
    }

    /** Si le tocaste a el, te saluda. */
    boolean reacciona(double x, double y, double ahora) {
        double pie = tr != null && tr.abajo ? pisoY : casaY;
        if (Math.abs(x - px) > 20 * k || y > pie + 6 * k || y < pie - 56 * k) return false;
        pide(SALUDAR, ahora);
        return true;
    }

    boolean tocaGato(double x, double y) {
        return Math.abs(x - gx) < 15 * k && y > casaY - 30 * k && y < casaY + 14 * k;
    }

    /** Avienta algo justo a donde tocaste. Falso si tiene las manos ocupadas. */
    boolean avienta(double x, double y, double ahora) {
        if (repite > 0 || !libre()) return false;
        blancoX = x;
        blancoY = y;
        blancoFijo = true;
        empieza(LANZAR, ahora);
        return true;
    }

    void avanza(double ahora, double hora) {
        if (repite <= 0) {
            if (ahora > fin + 60 || ahora < inicio) empieza(DESCANSAR, ahora);
            while (ahora >= fin) {
                double f = fin;
                if (pedida >= 0 && ahora - pedidaEn < 15) empieza(pedida, f);
                else if (actividad == DESCANSAR) empieza(elige(hora), f);
                else empieza(DESCANSAR, f);
                pedida = -1;
                if (actividad != LANZAR) blancoFijo = false;
            }
        }
        double s = ahora - inicio;
        if (repite > 0) s = ahora % repite;
        gatoE = s;
        gatoDura = repite > 0 ? repite : fin - inicio;
        int i = 0;
        while (i < tramos.size() - 1 && s >= tramos.get(i).dura) s -= tramos.get(i++).dura;
        tr = tramos.get(i);
        e = s;
        double u = tr.dura <= 0 ? 1 : Math.min(1, e / tr.dura);
        px = tr.x0 + (tr.x1 - tr.x0) * u;
        // el gato: a donde quiere ir
        double meta = gatoX;
        if (!tr.abajo && px != casaX) meta = gatoX + px - casaX;
        else if (tr.tipo == ACARICIA) meta = gatoX - (gatoX - casaX - 25 * k) * (Mundo.suave(.2, 1.3, e) - Mundo.suave(5.7, 6.8, e));
        else if (ronda()) meta = gatoX + 30 * k * (rampa(1, 2.7, gatoE) - rampa(gatoDura - 3, gatoDura - 1.3, gatoE));
        // y hasta donde alcanza a llegar caminando, aunque lo interrumpan
        double dt = ahora - antes, paso = meta - gx;
        antes = ahora;
        boolean seguido = dt > 0 && dt < 1;
        if (seguido && repite <= 0) paso = Math.max(-36 * k * dt, Math.min(36 * k * dt, paso));
        gx += paso;
        gatoCamina = seguido && Math.abs(paso) > .02 * k;
        if (gatoCamina) {
            gatoIzq = paso < 0;
            andado += Math.abs(paso) / k;
        }
    }

    private static double rampa(double a, double b, double x) {
        return Math.max(0, Math.min(1, (x - a) / (b - a)));
    }

    private boolean ronda() {
        return repite <= 0 && gatoModo == 1 && gatoDura > 8 && actividad != PASEAR && actividad != ACARICIAR && actividad != DORMIR;
    }

    /** La taza de la barda no se dibuja mientras la trae en la mano. */
    boolean tazaOcupada() {
        return tr.taza || tr.tipo == TOMA && e > .6 && e < 3.9;
    }

    /** Avance 0..1 de su bajada en esquis, o -1. */
    double bajada() {
        return tr.tipo == ESQUIA && e > BAJADA ? (e - BAJADA) / (tr.dura - BAJADA) : -1;
    }

    /** Esta sentado de espaldas, viendo el paisaje. */
    boolean sentado() {
        return tr.tipo == SENTADO || tr.tipo == TOMA || tr.tipo == ACARICIA || tr.tipo == DUERME || tr.tipo == LANZA;
    }

    boolean dormido() {
        return tr.tipo == DUERME;
    }

    /** Anda de pie o sentado a la altura de la barda. */
    private boolean arriba() {
        return !tr.abajo && tr.tipo != FUERA && tr.tipo != ESQUIA;
    }

    // ---------------------------------------------------------------- actuacion

    void pinta(Lienzo out) {
        gato(out);
        persona(out);
        adornos(out);
    }

    private static double entre(double a, double b, double f) {
        return a + (b - a) * f;
    }

    private void sombra(Lienzo out, double x, double y, double an) {
        for (int i = (int) (x - an * k); i < x + an * k; i++) for (int j = 0; j < k; j++) out.mezcla(i, (int) y + j, 0x0a0618, .38);
    }

    private void persona(Lienzo out) {
        if (tr.tipo == FUERA || tr.tipo == ESQUIA) return;
        Muneco q = muneco;
        q.limpia();
        q.reposo();
        q.viento = 2 * Math.PI * m.paso(.45, 0);
        boolean parpadea = m.paso(.28, .2) < .035;
        double x = px, y = tr.abajo ? pisoY : casaY, u = Math.min(1, e / Math.max(.01, tr.dura));
        double compas = m.paso(.8, 0);
        int tope = out.h;
        double[] der = null, izq = null;
        switch (tr.tipo) {
            case SENTADO:
                q.cabezaX = Math.round(.75 * m.onda(.2, .1));
                q.cabezaY = compas < .28 ? 1 : 0;
                q.sentado(null, null);
                break;
            case TOMA: {
                double va = Mundo.suave(.1, .6, e), sube = Mundo.suave(.7, 1.3, e) - Mundo.suave(3, 3.6, e), fin = Mundo.suave(3.9, 4.35, e);
                double f = va - fin;
                double tx = (tazaX - casaX) / k + 1;
                izq = new double[]{entre(-12, entre(tx, -13, sube), f), entre(-3, entre(-4, -24, sube), f)};
                q.enIzquierda = true;
                if (tazaOcupada()) q.objeto = Muneco.TAZA;
                q.cabezaX = -Math.round(sube);
                q.cabezaY = -Math.round(sube * (e > 1.5 && e < 2.8 ? 1.4 : .4));
                q.sentado(null, f > .04 ? izq : null);
                break;
            }
            case ACARICIA: {
                double f = Mundo.suave(1.3, 1.9, e) - Mundo.suave(5, 5.6, e);
                der = new double[]{entre(12, 23 + 2.6 * Math.sin(e * 6.5), f), entre(-3, -19.5 + Math.cos(e * 6.5), f)};
                q.cabezaX = Math.round(1.4 * f);
                q.sentado(f > .04 ? der : null, null);
                break;
            }
            case DUERME: {
                double f = Mundo.suave(0, 1.6, e) - Mundo.suave(tr.dura - .5, tr.dura, e);
                q.cabezaY = f * (2.2 + .9 * m.onda(.22, 0));
                q.cabezaX = f * 1.5;
                q.sentado(null, null);
                break;
            }
            case LANZA: {
                double junta = Mundo.suave(0, .35, e) - Mundo.suave(.45, .8, e), carga = Mundo.suave(.45, .85, e), tira = Mundo.suave(.95, 1.08, e), baja = Mundo.suave(1.3, 1.7, e);
                double hx = entre(12, 20, junta), hy = entre(-3, 0, junta);
                hx = entre(hx, 17, carga);
                hy = entre(hy, -31, carga);
                hx = entre(hx, 11, tira);
                hy = entre(hy, -30 + 4 * tira, tira);
                der = new double[]{entre(hx, 12, baja), entre(hy, -3, baja)};
                if (e > .4 && e < 1.02) q.objeto = montana() ? Muneco.BOLA : Muneco.AVION;
                q.ladea = 0;
                q.sentado(baja > .96 ? null : der, null);
                break;
            }
            case FESTEJA: {
                double f = Mundo.suave(0, .22, e) - Mundo.suave(1.6, 2, e), b = Math.sin(e * 15) * 1.6;
                der = new double[]{entre(12, 15, f), entre(-3, -32 + b, f)};
                izq = new double[]{entre(-12, -15, f), entre(-3, -32 - b, f)};
                q.cabezaY = -Math.round(Math.abs(b) * .5 * f);
                q.sentado(f > .04 ? der : null, f > .04 ? izq : null);
                break;
            }
            case SE_AVIENTA:
                tope = (int) casaY - 7;
                y += u * u * 52 * k - 7 * k * 4 * u * (1 - u);
                q.sentado(new double[]{15, -31}, new double[]{-15, -31});
                break;
            case REGRESA:
                if (u < .85) tope = (int) casaY - 7;
                y += (1 - Mundo.suave(0, .8, u)) * 46 * k - (u > .6 ? 3 * k * 4 * (u - .6) * (1 - u) / .16 : 0);
                q.sentado(u < .7 ? new double[]{14, -28} : null, u < .7 ? new double[]{-14, -28} : null);
                break;
            case VOLTEA:
            case VUELVE: {
                double f = tr.tipo == VOLTEA ? u : 1 - u;
                y -= 4 * k * Math.sin(Math.PI * u);
                if (f < .34) q.sentado(null, null);
                else {
                    q.vista = f < .7 ? Muneco.LADO : Muneco.FRENTE;
                    colgados(f);
                    q.parado();
                    y += 20 * k;
                }
                break;
            }
            case SALUDA:
                colgados(1);
                q.ojosCerrados = parpadea;
                q.sonrie = true;
                saluda(Mundo.suave(0, .35, e) - Mundo.suave(tr.dura - .4, tr.dura, e));
                q.parado();
                y += 20 * k;
                break;
            case BAJA: {
                double v = Math.max(0, (u - .18) / .82);
                y = entre(casaY + 20 * k, pisoY, v * v) - 9 * k * 4 * v * (1 - v);
                q.pies[1] = q.pies[3] = -6 * (1 - v);
                q.manos[0] = entre(10.6, 15, Math.sin(Math.PI * v));
                q.manos[2] = -q.manos[0];
                q.manos[1] = q.manos[3] = entre(-17.6, -38, Math.sin(Math.PI * v));
                if (u < .18) q.baja = u * 20;
                q.ojosCerrados = false;
                q.parado();
                break;
            }
            case SUBE: {
                double v = Mundo.suave(.2, 1, u);
                q.vista = Muneco.FRENTE;
                y = entre(pisoY, casaY + 20 * k, v) - 14 * k * 4 * v * (1 - v);
                q.pies[1] = q.pies[3] = -6 * v - 3 * Math.sin(Math.PI * v);
                q.manos[0] = entre(10.6, 14, Math.sin(Math.PI * v));
                q.manos[2] = -q.manos[0];
                q.manos[1] = q.manos[3] = entre(-17.6, -42, Math.sin(Math.PI * v));
                if (u < .2) q.baja = Math.sin(u / .2 * Math.PI) * 3;
                q.parado();
                break;
            }
            case SE_PARA:
            case SE_SIENTA: {
                double f = tr.tipo == SE_PARA ? u : 1 - u;
                if (f < .3) q.sentado(null, null);
                else {
                    double v = Mundo.suave(.3, 1, f);
                    q.vista = Muneco.ESPALDA;
                    if (f > .75) q.vista = Muneco.LADO;
                    q.baja = 9 * (1 - v);
                    q.manos[0] = 13;
                    q.manos[2] = -13;
                    q.manos[1] = q.manos[3] = -22;
                    if (q.vista == Muneco.LADO) {
                        q.manos[0] = 4;
                        q.manos[2] = -3;
                    }
                    q.parado();
                }
                break;
            }
            case CAMINA:
                anda();
                q.ojosCerrados = parpadea;
                q.parado();
                break;
            case MIRA:
                q.ojosCerrados = parpadea;
                if (e > .4) {
                    q.sonrie = true;
                    saluda(Mundo.suave(.5, .9, e) - Mundo.suave(tr.dura - .5, tr.dura - .1, e));
                } else q.vista = Muneco.LADO;
                if (q.vista == Muneco.LADO) q.manos[2] = -3;
                q.parado();
                break;
            case BAILA:
                baila();
                break;
            case ESTIRA: {
                double f = Mundo.suave(.1, .7, e) - Mundo.suave(1.9, 2.5, e);
                q.manos[0] = entre(10.6, 9, f);
                q.manos[2] = -q.manos[0];
                q.manos[1] = q.manos[3] = entre(-17.6, -51 - Math.sin(e * 9) * .6, f);
                q.ojosCerrados = f > .4;
                q.bocaAbierta = f > .6;
                q.baja = -.9 * f;
                q.parado();
                break;
            }
            case JUEGA: {
                q.vista = Muneco.LADO;
                double a = Math.sin(e * 17), b = Math.sin(e * 11 + 1);
                q.manos[0] = 12 + .8 * a;
                q.manos[1] = -19 - Math.max(0, b);
                q.manos[2] = 13.5;
                q.manos[3] = -19.5 - Math.max(0, a);
                q.pies[0] = 3;
                q.pies[2] = -3;
                q.ladea = .7 * m.onda(.5, 0);
                q.baja = .5 + .5 * m.onda(1, 0);
                q.ojosCerrados = parpadea;
                q.parado();
                break;
            }
            case GANA: {
                double b = Math.abs(Math.sin(e / tr.dura * 3 * Math.PI));
                y -= 9 * k * b;
                q.manos[0] = 12;
                q.manos[2] = -12;
                q.manos[1] = q.manos[3] = -47 + 2 * b;
                q.bocaAbierta = true;
                q.pies[1] = q.pies[3] = -1.5 * b;
                q.parado();
                break;
            }
            default: { // RIEGA
                q.vista = Muneco.LADO;
                q.izquierda = true;
                double f = Mundo.suave(0, .5, e) - Mundo.suave(tr.dura - .5, tr.dura, e);
                q.objeto = Muneco.REGADERA;
                q.manos[0] = entre(8, 10.5, f);
                q.manos[1] = entre(-19, -35 + .8 * Math.sin(e * 4), f);
                q.manos[2] = -2;
                q.pies[0] = 3;
                q.pies[2] = -3;
                q.parado();
            }
        }
        if (tr.taza && tr.tipo == CAMINA) vapor(out, px + (tr.x1 < tr.x0 ? -11 : 11) * k, y - 32 * k);
        if (tr.tipo != SE_AVIENTA && tr.tipo != REGRESA && tr.tipo != BAJA && tr.tipo != SUBE && tr.tipo != GANA) {
            sombra(out, x, tr.abajo ? pisoY : casaY, tr.abajo || tr.tipo == CAMINA || tr.tipo == BAILA || tr.tipo == MIRA || tr.tipo == ESTIRA ? 9 : 15);
        }
        q.pega(out, x, y, tope, m);
    }

    /** Sentado de frente con los pies al aire. */
    private void colgados(double f) {
        Muneco q = muneco;
        double c = m.onda(.55, 0);
        q.pies[0] = q.vista == Muneco.LADO ? 6 : 4.4;
        q.pies[2] = q.vista == Muneco.LADO ? 4 : -4.4;
        q.pies[1] = -6 + (f >= 1 ? 1.2 * c : 0);
        q.pies[3] = -6 - (f >= 1 ? 1.2 * c : 0);
        q.manos[0] = q.vista == Muneco.LADO ? 3 : 12;
        q.manos[2] = q.vista == Muneco.LADO ? -2 : -12;
        q.manos[1] = q.manos[3] = -20;
    }

    private void saluda(double f) {
        Muneco q = muneco;
        q.manos[0] = entre(q.manos[0], 15 + 3.4 * Math.sin(e * 13), f);
        q.manos[1] = entre(q.manos[1], -46 + 1.2 * Math.abs(Math.sin(e * 13)), f);
        q.cabezaX = Math.round(-.8 * f);
    }

    private void anda() {
        Muneco q = muneco;
        q.vista = Muneco.LADO;
        q.izquierda = tr.x1 < tr.x0;
        double f = Math.abs(px - tr.x0) / k / 24;
        for (int p = 0; p < 2; p++) {
            double v = f + p * .5;
            v -= Math.floor(v);
            double x = v < .5 ? 6 - 24 * v : -6 + 24 * (v - .5), y = v < .5 ? 0 : -4 * Math.sin((v - .5) * 2 * Math.PI);
            q.pies[p * 2] = x;
            q.pies[p * 2 + 1] = y;
            q.manos[2 - p * 2] = x * .95;
            q.manos[3 - p * 2] = -19.5 - Math.abs(x) * .25;
        }
        q.baja = -.9 * Math.abs(Math.sin(f * 2 * Math.PI));
        if (tr.taza) {
            q.objeto = Muneco.TAZA;
            q.manos[0] = 10;
            q.manos[1] = -26 + q.baja;
        }
    }

    private void baila() {
        Muneco q = muneco;
        // 1.6 golpes por segundo: los mismos de la grabadora
        double g = e * 1.6, c = g - Math.floor(g), sube = Math.sin(Math.PI * c);
        int n = (int) Math.floor(g), paso = n / 2 % 4;
        int s = n % 2 == 0 ? 1 : -1;
        q.baja = 2.4 * (1 - sube);
        q.ladea = s * 2.2 * sube;
        q.ojosCerrados = paso == 1;
        q.sonrie = true;
        if (paso == 0) {             // manos arriba, una y una
            q.manos[0] = 13;
            q.manos[1] = s > 0 ? -48 : -30;
            q.manos[2] = -13;
            q.manos[3] = s > 0 ? -30 : -48;
        } else if (paso == 1) {      // hombros
            q.manos[0] = 12 + s;
            q.manos[2] = -12 + s;
            q.manos[1] = -24 - 3 * s;
            q.manos[3] = -24 + 3 * s;
        } else if (paso == 2) {      // vuelta
            q.vista = c < .25 ? Muneco.FRENTE : c < .5 ? Muneco.LADO : c < .75 ? Muneco.ESPALDA : Muneco.LADO;
            q.izquierda = c >= .75;
            if (q.vista == Muneco.LADO) {
                q.manos[0] = 8;
                q.manos[2] = -7;
            } else {
                q.manos[0] = 15;
                q.manos[2] = -15;
            }
            q.manos[1] = q.manos[3] = -30;
            q.ladea = 0;
        } else {                     // apunta al cielo
            q.manos[0] = s > 0 ? 16 : 9;
            q.manos[1] = s > 0 ? -46 : -22;
            q.manos[2] = -11;
            q.manos[3] = -22;
        }
        if (q.vista != Muneco.LADO) {
            q.pies[0] = 5 + (s > 0 ? 2 * sube : 0);
            q.pies[1] = s > 0 ? -2.4 * sube : 0;
            q.pies[2] = -5 - (s < 0 ? 2 * sube : 0);
            q.pies[3] = s < 0 ? -2.4 * sube : 0;
        }
        q.parado();
    }

    private void gato(Lienzo out) {
        Muneco q = muneco;
        sombra(out, gx, casaY, 8);
        double cola = m.paso(.27, 0);
        if (gatoCamina) {
            q.gatoCamina(andado * .42, gatoIzq, cola);
        } else if (gatoModo == 2 && repite <= 0 && actividad != ACARICIAR && actividad != PASEAR) {
            q.gatoDormido(.5 + .5 * m.onda(.3, 0));
            if (!dormido()) zetas(out, gx + 6 * k, casaY - 12 * k, 2);
        } else {
            double p = m.paso(1 / 15.0, .45), toque = m.toques[0] == null ? 99 : m.corrido - m.toques[0][2];
            boolean ve = p < .22 || toque >= 0 && toque < 3.5 || tr.tipo == SALUDA || tr.tipo == MIRA;
            if (tr.tipo == ACARICIA) ve = e > 1.7 && e < 5.4;
            boolean cierra = tr.tipo == ACARICIA || p > .07 && p < .083 || p > .15 && p < .163;
            double o = m.paso(.2, .3);
            q.gatoSentado(ve ? cierra ? 2 : 1 : 0, cola, o < .03 || o > .06 && o < .09);
            q.pega(out, gx, casaY, out.h, m);
            if (ve && !cierra && m.noche() > .3) {
                int[][] ojos = {{4, 5}, {5, 5}, {4, 6}, {10, 5}, {11, 5}, {10, 6}};
                for (int i = 0; i < ojos.length; i++) bloque(out, gx + (ojos[i][0] - 8) * k, casaY + (ojos[i][1] - 21) * k, 0xb8ff80, .8 * m.noche());
            }
            return;
        }
        q.pega(out, gx, casaY, out.h, m);
    }

    // ---------------------------------------------------------------- adornos

    private void bloque(Lienzo out, double x, double y, int c, double a) {
        int ix = (int) Math.round(x), iy = (int) Math.round(y);
        for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) out.mezcla(ix + i, iy + j, c, a);
    }

    private static final String[] AMOR = {".x.x.", "xxxxx", "xxxxx", ".xxx.", "..x.."};
    private static final String[] ZETA = {"xxxx", "..x.", ".x..", "xxxx"};

    private void sello(Lienzo out, String[] s, double x, double y, int c, double a) {
        for (int j = 0; j < s.length; j++) for (int i = 0; i < s[j].length(); i++) {
            if (s[j].charAt(i) == 'x') bloque(out, Math.round(x) + i * k, Math.round(y) + j * k, c, a);
        }
    }

    private void zetas(Lienzo out, double x, double y, int n) {
        for (int i = 0; i < n; i++) {
            double p = m.paso(.25, i / (double) n);
            sello(out, ZETA, x + (p * 13 + Math.sin(p * 7) * 2) * k, y - p * 22 * k, 0xe8ecff, Math.min(1, Math.min(p * 5, (1 - p) * 2)));
        }
    }

    private void vapor(Lienzo out, double x, double y) {
        for (int i = 0; i < 12; i++) {
            double p = m.paso(.5, i / 12.0);
            bloque(out, x + Math.sin(p * 7) * (1 + p * 2) * k, y - p * 13 * k, 0xffffff, .5 * (1 - p));
        }
    }

    private void adornos(Lienzo out) {
        switch (tr.tipo) {
            case ACARICIA:
                if (e > 2) for (int i = 0; i < 4; i++) {
                    double p = (e - 2 - i * .8) / 1.7;
                    if (p > 0 && p < 1) sello(out, AMOR, gx + (Math.sin(p * 6 + i * 2) * 3 - 2 + (i % 2) * 7) * k, casaY - (26 + p * 22) * k, 0xff5f8f, Math.min(1, (1 - p) * 2));
                }
                break;
            case SALUDA:
                if (e > .5 && e < 2.8) {
                    double p = (e - .5) / 2.3;
                    sello(out, AMOR, casaX + (19 + Math.sin(p * 6) * 2) * k, casaY - (34 + p * 14) * k, 0xff5f8f, Math.min(1, Math.min(p * 8, (1 - p) * 3)));
                }
                break;
            case DUERME:
                if (e > 1.5 && e < tr.dura - 1) zetas(out, casaX + 9 * k, casaY - 38 * k, 3);
                break;
            case RIEGA:
                if (e > .6 && e < tr.dura - .5) for (int i = 0; i < 16; i++) {
                    double p = m.paso(2.2, i / 16.0), r = Lienzo.azar(i, 3, 81) - .5;
                    bloque(out, px - 24 - r * 5 - p * 2, pisoY - 36 + p * p * 26, i % 3 == 0 ? 0xffffff : 0x8ad0ff, .9);
                }
                if (e > 2) for (int i = 0; i < 5; i++) {
                    double b = m.paso(1.3, i * .21);
                    int sx = 46 + (int) (Lienzo.azar(i, 7, 81) * 17), sy = 468 + (int) (Lienzo.azar(i, 8, 81) * 20);
                    if (b < .5) {
                        out.mezcla(sx, sy, 0xffffff, 1);
                        out.mezcla(sx - 1, sy, 0xfff0a0, .7);
                        out.mezcla(sx + 1, sy, 0xfff0a0, .7);
                        out.mezcla(sx, sy - 1, 0xfff0a0, .7);
                        out.mezcla(sx, sy + 1, 0xfff0a0, .7);
                    }
                }
                break;
            case GANA:
                for (int i = 0; i < 26; i++) {
                    double a = i * 2.4, r = (8 + 26 * Lienzo.azar(i, 9, 81)) * (1 - Math.exp(-e * 3));
                    bloque(out, 209 + Math.cos(a) * r, 470 + Math.sin(a) * r * .8 + e * e * 12, new int[]{0xff5fa8, 0xffd050, 0x5dffa0, 0x38e8ff}[i % 4], Math.min(1, (tr.dura - e) * 2));
                }
                break;
            case LANZA:
                proyectil(out);
                break;
            default:
        }
    }

    /** Bola de nieve en la montana, avion de papel en la azotea. */
    private void proyectil(Lienzo out) {
        double s = e - 1.02;
        if (s < 0) return;
        double x0 = casaX + 11 * k, y0 = casaY - 30 * k;
        if (!montana()) {
            double p = s / (tr.dura - 1.02);
            if (p >= 1) return;
            double x = x0 + p * 62 + 16 * Math.sin(p * 7), y = y0 - 78 * p + 11 * Math.sin(p * 9 + 1);
            double v = Math.cos(p * 7) * 112 + 62;
            int d = v > 0 ? 1 : -1;
            double a = Math.min(1, (1 - p) * 4);
            int n = p < .35 ? 6 : p < .7 ? 4 : 3;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j <= (n - i) / 2; j++) out.mezcla((int) (x + d * i), (int) y - j, j == 0 ? 0xc8d0f0 : 0xffffff, a);
            }
            out.mezcla((int) x, (int) y + 1, 0x8a90c0, a);
            return;
        }
        double tx = blancoX, ty = blancoY;
        if (!blancoFijo) {
            tx = 250 + Lienzo.azar(numero, 4, 82) * 60;
            ty = 520 + Lienzo.azar(numero, 5, 82) * 70;
            if (Lienzo.azar(numero, 6, 82) < .5) {      // al mono de nieve
                tx = 328;
                ty = 626;
            }
        }
        double p = s / .75;
        if (p < 1) {
            double x = entre(x0, tx, p), y = entre(y0, ty, p) - Math.sin(Math.PI * p) * 70, r = entre(5, 2.2, p);
            disco(out, x, y, r, 0xffffff, 0xc8d8f4);
            for (int i = 1; i < 5; i++) {
                double v = Math.max(0, p - i * .035);
                out.mezcla((int) entre(x0, tx, v), (int) (entre(y0, ty, v) - Math.sin(Math.PI * v) * 70), 0xffffff, .5 - i * .1);
            }
        } else salpica(out, tx, ty, s - .75);
    }

    static void disco(Lienzo out, double x, double y, double r, int c, int sombra) {
        for (int j = (int) -r - 1; j <= r + 1; j++) for (int i = (int) -r - 1; i <= r + 1; i++) {
            if (i * i + j * j <= r * r) out.mezcla((int) Math.round(x) + i, (int) Math.round(y) + j, i + j > r * .7 ? sombra : c, 1);
        }
    }

    /** La bola de nieve al reventar. */
    static void salpica(Lienzo out, double x, double y, double s) {
        if (s < 0 || s > 1.1) return;
        double f = 1 - s / 1.1;
        for (int i = 0; i < 34; i++) {
            double a = i * 2.4, r = (4 + 20 * Lienzo.azar(i, 3, 83)) * (1 - Math.exp(-s * 6));
            int gx = (int) Math.round(x + Math.cos(a) * r), gy = (int) Math.round(y + Math.sin(a) * r * .7 - 9 * s + 46 * s * s);
            for (int j = 0; j < (i % 3 == 0 ? 2 : 1); j++) for (int q = 0; q < (i % 3 == 0 ? 2 : 1); q++) out.mezcla(gx + q, gy + j, 0xffffff, f);
        }
        if (s < .3) disco(out, x, y, 7 * (1 - s / .3) + 2, 0xffffff, 0xe0ecff);
    }
}
