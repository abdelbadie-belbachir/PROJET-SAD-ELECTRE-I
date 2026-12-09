package com.mycompany.projet_sad;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Implémentation de la méthode multicritère ELECTRE I (problématique de choix).
 */
public class ElectreSolver {
    private static final double EPS = 1e-9;
    private static final int MAX_ALTERNATIVES = 20;

    private final int m;
    private final int n;
    private final double[][] perf;
    private final boolean[] maximiser;
    private final double[] poids;
    private final double muC;
    private final double muD;

    private double[][] G;
    private double[] W;
    private double[][] C;
    private double[][] D;
    private boolean[][] S;
    private double delta;
    private final List<List<Integer>> noyaux = new ArrayList<>();

    public ElectreSolver(double[][] perf, boolean[] maximiser, double[] poids, double muC, double muD) {
        this.m = perf.length;
        this.n = perf[0].length;
        if (m < 2) {
            throw new IllegalArgumentException("Il faut au moins 2 alternatives.");
        }
        if (m > MAX_ALTERNATIVES) {
            throw new IllegalArgumentException("Le calcul du noyau est limité à " + MAX_ALTERNATIVES + " alternatives.");
        }
        double somme = 0;
        for (double w : poids) {
            somme += w;
        }
        if (somme <= 0) {
            throw new IllegalArgumentException("La somme des poids doit être strictement positive.");
        }
        this.perf = perf;
        this.maximiser = maximiser;
        this.poids = poids;
        this.muC = muC;
        this.muD = muD;
    }

    /** Exécute toutes les étapes de la méthode. */
    public void resoudre() {
        normaliser();
        calculerConcordance();
        calculerDiscordance();
        construireSurclassement();
        extraireNoyaux();
    }

    /** Normalisation de la matrice sur [0,1] (tous les critères deviennent à maximiser) + poids normalisés. */
    private void normaliser() {
        G = new double[m][n];
        W = new double[n];
        double somme = 0;
        for (double w : poids) {
            somme += w;
        }
        delta = 0;
        for (int j = 0; j < n; j++) {
            W[j] = poids[j] / somme;
            double min = perf[0][j];
            double max = perf[0][j];
            for (int i = 1; i < m; i++) {
                min = Math.min(min, perf[i][j]);
                max = Math.max(max, perf[i][j]);
            }
            for (int i = 0; i < m; i++) {
                if (max == min) {
                    G[i][j] = 1;
                } else if (maximiser[j]) {
                    G[i][j] = (perf[i][j] - min) / (max - min);
                } else {
                    G[i][j] = (max - perf[i][j]) / (max - min);
                }
            }
            // δ = plus grande différence entre deux alternatives sur un même critère (dans G)
            double gMin = G[0][j];
            double gMax = G[0][j];
            for (int i = 1; i < m; i++) {
                gMin = Math.min(gMin, G[i][j]);
                gMax = Math.max(gMax, G[i][j]);
            }
            delta = Math.max(delta, gMax - gMin);
        }
    }

    /** C(a,b) = somme des W_k pour les critères où G_k(a) >= G_k(b). */
    private void calculerConcordance() {
        C = new double[m][m];
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                if (a == b) {
                    continue;
                }
                for (int k = 0; k < n; k++) {
                    if (G[a][k] >= G[b][k] - EPS) {
                        C[a][b] += W[k];
                    }
                }
            }
        }
    }

    /** D(a,b) = 0 si a est au moins aussi bon que b partout, sinon (1/δ) * max des écarts en faveur de b. */
    private void calculerDiscordance() {
        D = new double[m][m];
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                if (a == b) {
                    continue;
                }
                double ecartMax = 0;
                for (int j = 0; j < n; j++) {
                    double ecart = G[b][j] - G[a][j];
                    if (ecart > EPS) {
                        ecartMax = Math.max(ecartMax, ecart);
                    }
                }
                D[a][b] = ecartMax == 0 ? 0 : ecartMax / delta;
            }
        }
    }

    /** aSb <=> C(a,b) >= μc ET D(a,b) <= μd. */
    private void construireSurclassement() {
        S = new boolean[m][m];
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                S[a][b] = a != b && C[a][b] >= muC - EPS && D[a][b] <= muD + EPS;
            }
        }
    }

    /** Teste tous les sous-ensembles (représentés par un masque binaire) et garde ceux qui forment un noyau. */
    private void extraireNoyaux() {
        for (int masque = 1; masque < (1 << m); masque++) {
            if (estNoyau(masque)) {
                List<Integer> noyau = new ArrayList<>();
                for (int i = 0; i < m; i++) {
                    if ((masque & (1 << i)) != 0) {
                        noyau.add(i);
                    }
                }
                noyaux.add(noyau);
            }
        }
    }

    /**
     * Stabilité interne : aucun élément de N n'est surclassé par un autre élément de N.
     * Stabilité externe : tout élément hors de N est surclassé par au moins un élément de N.
     */
    private boolean estNoyau(int masque) {
        for (int b = 0; b < m; b++) {
            boolean dansN = (masque & (1 << b)) != 0;
            boolean surclasse = false;
            for (int a = 0; a < m; a++) {
                if (a != b && (masque & (1 << a)) != 0 && S[a][b]) {
                    surclasse = true;
                    break;
                }
            }
            if (dansN && surclasse) {
                return false;
            }
            if (!dansN && !surclasse) {
                return false;
            }
        }
        return true;
    }

    /** Construit le rapport textuel complet. */
    public String getRapport() {
        StringBuilder sb = new StringBuilder();
        sb.append("========== RAPPORT ELECTRE I ==========\n\n");
        sb.append(String.format(Locale.US, "Seuil de concordance μc = %.3f\n", muC));
        sb.append(String.format(Locale.US, "Seuil de discordance μd = %.3f\n", muD));
        sb.append(String.format(Locale.US, "Écart maximal δ (matrice normalisée) = %.3f\n\n", delta));

        ajouterMatrice(sb, "1) Matrice normalisée G :", G, "C", false);

        sb.append("2) Poids normalisés W :\n");
        for (int j = 0; j < n; j++) {
            sb.append(String.format(Locale.US, "   W(C%d) = %.3f\n", j + 1, W[j]));
        }
        sb.append("\n");

        ajouterMatrice(sb, "3) Matrice de concordance C :", C, "A", true);
        ajouterMatrice(sb, "4) Matrice de discordance D :", D, "A", true);

        sb.append("5) Relations de surclassement (aSb) :\n");
        boolean aucune = true;
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                if (S[a][b]) {
                    aucune = false;
                    sb.append(String.format(Locale.US, "   A%d S A%d   (C = %.3f, D = %.3f)\n",
                            a + 1, b + 1, C[a][b], D[a][b]));
                }
            }
        }
        if (aucune) {
            sb.append("   Aucune relation de surclassement.\n");
        }
        sb.append("\n");

        sb.append("6) Noyau N (recommandation finale) :\n");
        if (noyaux.isEmpty()) {
            sb.append("   Aucun noyau n'existe (circuit dans le graphe).\n");
            sb.append("   Modifiez les seuils μc et μd puis relancez le calcul.\n");
        } else {
            for (int k = 0; k < noyaux.size(); k++) {
                StringBuilder liste = new StringBuilder();
                for (int i : noyaux.get(k)) {
                    if (liste.length() > 0) {
                        liste.append(", ");
                    }
                    liste.append("A").append(i + 1);
                }
                String prefixe = noyaux.size() > 1 ? "Noyau " + (k + 1) + " = " : "N = ";
                sb.append("   ").append(prefixe).append("{ ").append(liste).append(" }\n");
            }
        }
        return sb.toString();
    }

    private void ajouterMatrice(StringBuilder sb, String titre, double[][] mat, String prefixeCol, boolean diagonale) {
        sb.append(titre).append("\n");
        sb.append(String.format("%-6s", ""));
        for (int j = 0; j < mat[0].length; j++) {
            sb.append(String.format("%8s", prefixeCol + (j + 1)));
        }
        sb.append("\n");
        for (int i = 0; i < mat.length; i++) {
            sb.append(String.format("%-6s", "A" + (i + 1)));
            for (int j = 0; j < mat[i].length; j++) {
                if (diagonale && i == j) {
                    sb.append(String.format("%8s", "-"));
                } else {
                    sb.append(String.format(Locale.US, "%8.3f", mat[i][j]));
                }
            }
            sb.append("\n");
        }
        sb.append("\n");
    }
}