/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.projet_sad;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Abdelbadie
 */
public class ElectreFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(ElectreFrame.class.getName());

    /**
     * Creates new form ElectreFrame
     */
    public ElectreFrame() {
        initComponents();
        btnExempleActionPerformed(null);
    }
    
    private DefaultTableModel creerModele(int m, int n) {
        String[] cols = new String[n + 1];
        cols[0] = "";
        for (int j = 1; j <= n; j++) {
            cols[j] = "C" + j;
        }
        DefaultTableModel model = new DefaultTableModel(cols, m + 2) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return c > 0;
            }
        };
        model.setValueAt("Sens (Max/Min)", 0, 0);
        model.setValueAt("Poids", 1, 0);
        for (int i = 1; i <= m; i++) {
            model.setValueAt("A" + i, i + 1, 0);
        }
        return model;
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private String lire(int r, int c) {
        Object v = tableDonnees.getValueAt(r, c);
        return v == null ? "" : v.toString().trim();
    }

    private Double lireNombre(int r, int c, String nom) {
        String s = lire(r, c).replace(',', '.');
        tableDonnees.changeSelection(r, c, false, false);
        if (s.isEmpty()) {
            erreur("Case vide : " + nom);
            return null;
        }
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            erreur("Valeur non numérique : " + nom);
            return null;
        }
    }

    private void btnGenererActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            int m = Integer.parseInt(txtNbAlt.getText().trim());
            int n = Integer.parseInt(txtNbCrit.getText().trim());
            if (m < 2 || m > 20 || n < 1) {
                erreur("Le nombre d'alternatives doit être entre 2 et 20, et le nombre de critères au moins 1.");
                return;
            }
            tableDonnees.setModel(creerModele(m, n));
        } catch (NumberFormatException e) {
            erreur("Saisissez des entiers valides pour le nombre d'alternatives et de critères.");
        }
    }

    private void btnExempleActionPerformed(java.awt.event.ActionEvent evt) {
        Object[][] data = {
            {"Max", "Min", "Max"},
            {5, 3, 2},
            {80, 140, 7},
            {60, 150, 9},
            {90, 300, 6},
            {50, 120, 5}
        };
        DefaultTableModel model = creerModele(4, 3);
        for (int i = 0; i < data.length; i++) {
            for (int j = 0; j < 3; j++) {
                model.setValueAt(data[i][j], i, j + 1);
            }
        }
        tableDonnees.setModel(model);
        txtNbAlt.setText("4");
        txtNbCrit.setText("3");
        txtSeuilC.setText("0.7");
        txtSeuilD.setText("0.3");
    }

    private void btnImporterActionPerformed(java.awt.event.ActionEvent evt) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Fichiers CSV / TXT", "csv", "txt"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            List<String> lignes = new ArrayList<>();
            for (String l : Files.readAllLines(fc.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
                l = l.replace("\uFEFF", "").trim();
                if (!l.isEmpty()) {
                    lignes.add(l);
                }
            }
            if (lignes.size() < 3) {
                throw new IllegalArgumentException("Le fichier doit contenir au moins 3 lignes (sens, poids, une alternative).");
            }
            String sep = lignes.get(0).contains(";") ? ";" : lignes.get(0).contains("\t") ? "\t" : ",";
            int n = lignes.get(0).split(sep, -1).length;
            int m = lignes.size() - 2;
            DefaultTableModel model = creerModele(m, n);
            for (int i = 0; i < lignes.size(); i++) {
                String[] val = lignes.get(i).split(sep, -1);
                if (val.length != n) {
                    throw new IllegalArgumentException("Ligne " + (i + 1) + " : " + val.length + " valeurs au lieu de " + n + ".");
                }
                for (int j = 0; j < n; j++) {
                    model.setValueAt(val[j].trim(), i, j + 1);
                }
            }
            tableDonnees.setModel(model);
            txtNbAlt.setText(String.valueOf(m));
            txtNbCrit.setText(String.valueOf(n));
        } catch (IOException e) {
            erreur("Impossible de lire le fichier : " + e.getMessage());
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        }
    }

    private void btnCalculerActionPerformed(java.awt.event.ActionEvent evt) {
        if (tableDonnees.isEditing()) {
            tableDonnees.getCellEditor().stopCellEditing();
        }
        int m = tableDonnees.getRowCount() - 2;
        int n = tableDonnees.getColumnCount() - 1;
        if (m < 2 || n < 1) {
            erreur("Générez d'abord le tableau (au moins 2 alternatives et 1 critère).");
            return;
        }
        double muC = 0, muD = 0;
        try {
            muC = Double.parseDouble(txtSeuilC.getText().trim().replace(',', '.'));
            muD = Double.parseDouble(txtSeuilD.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            erreur("Les seuils μc et μd doivent être des nombres.");
            return;
        }
        if (muC < 0 || muC > 1 || muD < 0 || muD > 1) {
            erreur("Les seuils μc et μd doivent appartenir à l'intervalle [0, 1].");
            return;
        }
        boolean[] maxi = new boolean[n];
        double[] poids = new double[n];
        double[][] perf = new double[m][n];
        for (int j = 0; j < n; j++) {
            String sens = lire(0, j + 1);
            if (sens.equalsIgnoreCase("Max")) {
                maxi[j] = true;
            } else if (!sens.equalsIgnoreCase("Min")) {
                tableDonnees.changeSelection(0, j + 1, false, false);
                erreur("Le sens du critère C" + (j + 1) + " doit être « Max » ou « Min ».");
                return;
            }
            Double p = lireNombre(1, j + 1, "poids du critère C" + (j + 1));
            if (p == null) {
                return;
            }
            if (p < 0) {
                tableDonnees.changeSelection(1, j + 1, false, false);
                erreur("Le poids du critère C" + (j + 1) + " ne peut pas être négatif.");
                return;
            }
            poids[j] = p;
            for (int i = 0; i < m; i++) {
                Double v = lireNombre(i + 2, j + 1, "performance de A" + (i + 1) + " sur C" + (j + 1));
                if (v == null) {
                    return;
                }
                perf[i][j] = v;
            }
        }
        try {
            ElectreSolver solver = new ElectreSolver(perf, maxi, poids, muC, muD);
            solver.resoudre();
            txtResultats.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
            txtResultats.setText(solver.getRapport());
            txtResultats.setCaretPosition(0);
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        }
    }

    private void btnSauvegarderActionPerformed(java.awt.event.ActionEvent evt) {
        if (txtResultats.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun résultat à sauvegarder. Lancez d'abord le calcul.",
                    "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Fichier texte (*.txt)", "txt"));
        fc.setSelectedFile(new File("resultats_electre.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".txt")) {
            f = new File(f.getPath() + ".txt");
        }
        if (f.exists() && JOptionPane.showConfirmDialog(this, "Le fichier existe déjà. Le remplacer ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Files.write(f.toPath(), txtResultats.getText().getBytes(StandardCharsets.UTF_8));
            JOptionPane.showMessageDialog(this, "Résultats enregistrés dans :\n" + f.getAbsolutePath(),
                    "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            erreur("Échec de l'enregistrement : " + e.getMessage());
        }
    }

    private void btnAideActionPerformed(java.awt.event.ActionEvent evt) {
        String aide = "MODE D'EMPLOI\n"
                + "1. Saisissez le nombre d'alternatives et de critères, puis cliquez sur « Générer »\n"
                + "    (ou utilisez « Exemple » / « Importer »).\n"
                + "2. Ligne « Sens » : Max ou Min pour chaque critère.\n"
                + "3. Ligne « Poids » : le poids de chaque critère (nombre positif).\n"
                + "4. Lignes suivantes : les performances de chaque alternative.\n"
                + "5. Saisissez les seuils μc et μd (entre 0 et 1), puis cliquez sur « Calculer ».\n"
                + "6. « Sauvegarder » enregistre le rapport dans un fichier .txt.\n\n"
                + "FORMAT D'IMPORT (.csv / .txt)\n"
                + "Ligne 1 : sens (ex. Max;Min;Max)\n"
                + "Ligne 2 : poids (ex. 5;3;2)\n"
                + "Lignes suivantes : une alternative par ligne.\n"
                + "Séparateur : point-virgule, virgule ou tabulation.\n\n"
                + "PRINCIPE D'ELECTRE I\n"
                + "Une alternative a surclasse b si une majorité de critères la favorise\n"
                + "(concordance C(a,b) >= μc) et si aucun critère ne la désavantage trop\n"
                + "fortement (discordance D(a,b) <= μd). Le noyau du graphe de surclassement\n"
                + "regroupe les alternatives non surclassées entre elles, qui surclassent\n"
                + "toutes les autres : c'est la recommandation finale.";
        JOptionPane.showMessageDialog(this, aide, "Aide", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        txtNbAlt = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        txtNbCrit = new javax.swing.JTextField();
        btnGenerer = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        txtSeuilC = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtSeuilD = new javax.swing.JTextField();
        btnExemple = new javax.swing.JButton();
        btnImporter = new javax.swing.JButton();
        btnCalculer = new javax.swing.JButton();
        btnSauvegarder = new javax.swing.JButton();
        btnAide = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tableDonnees = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        txtResultats = new javax.swing.JTextArea();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Aide a la Decision Multicritere-Methode ELECTRE");

        jLabel1.setText("NB Alternatives :");

        txtNbAlt.setText("4");

        jLabel2.setText("NB Criteres :");

        txtNbCrit.setText("3");

        btnGenerer.setText("Generer");
        btnGenerer.addActionListener(this::btnGenererActionPerformed);

        jLabel3.setText("Seuil µc :");

        txtSeuilC.setText("0.7");

        jLabel4.setText("Seuil µd :");

        txtSeuilD.setText("0.3");

        btnExemple.setText("Exemple");
        btnExemple.addActionListener(this::btnExempleActionPerformed);

        btnImporter.setText("Importer CSV");
        btnImporter.addActionListener(this::btnImporterActionPerformed);

        btnCalculer.setText("Calculer");
        btnCalculer.addActionListener(this::btnCalculerActionPerformed);

        btnSauvegarder.setText("Sauvegarder");
        btnSauvegarder.addActionListener(this::btnSauvegarderActionPerformed);

        btnAide.setText("Aide");
        btnAide.addActionListener(this::btnAideActionPerformed);

        tableDonnees.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(tableDonnees);

        txtResultats.setColumns(20);
        txtResultats.setRows(5);
        jScrollPane2.setViewportView(txtResultats);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jScrollPane1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(30, 30, 30)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel1)
                            .addComponent(btnExemple))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtNbAlt, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(30, 30, 30)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(txtNbCrit, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(btnImporter))
                        .addGap(25, 25, 25)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnGenerer)
                                .addGap(18, 18, 18)
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtSeuilC, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnCalculer)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnSauvegarder)))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtSeuilD, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(13, 13, 13)
                                .addComponent(btnAide)))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 709, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(54, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(txtNbAlt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel2)
                    .addComponent(txtNbCrit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnGenerer)
                    .addComponent(jLabel3)
                    .addComponent(txtSeuilC, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4)
                    .addComponent(txtSeuilD, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnExemple)
                    .addComponent(btnImporter)
                    .addComponent(btnCalculer)
                    .addComponent(btnSauvegarder)
                    .addComponent(btnAide))
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 241, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 136, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnExempleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExempleActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnExempleActionPerformed

    private void btnImporterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImporterActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnImporterActionPerformed

    private void btnGenererActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenererActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnGenererActionPerformed

    private void btnCalculerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCalculerActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnCalculerActionPerformed

    private void btnSauvegarderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSauvegarderActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnSauvegarderActionPerformed

    private void btnAideActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAideActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnAideActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new ElectreFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAide;
    private javax.swing.JButton btnCalculer;
    private javax.swing.JButton btnExemple;
    private javax.swing.JButton btnGenerer;
    private javax.swing.JButton btnImporter;
    private javax.swing.JButton btnSauvegarder;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tableDonnees;
    private javax.swing.JTextField txtNbAlt;
    private javax.swing.JTextField txtNbCrit;
    private javax.swing.JTextArea txtResultats;
    private javax.swing.JTextField txtSeuilC;
    private javax.swing.JTextField txtSeuilD;
    // End of variables declaration//GEN-END:variables
}
