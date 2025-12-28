package BK.binom.banquedigitale.web;

import BK.binom.banquedigitale.entity.AdminAudit;
import BK.binom.banquedigitale.entity.CompteBancaire;
import BK.binom.banquedigitale.entity.Operation;
import BK.binom.banquedigitale.repository.AdminAuditRepository;
import BK.binom.banquedigitale.repository.CompteRepository;
import BK.binom.banquedigitale.repository.OperationRepository;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@CrossOrigin("*")
@RequestMapping("/api")
public class ReportsController {

    private final OperationRepository operationRepository;
    private final CompteRepository compteRepository;
    private final AdminAuditRepository auditRepository;

    public ReportsController(OperationRepository operationRepository, CompteRepository compteRepository, AdminAuditRepository auditRepository) {
        this.operationRepository = operationRepository;
        this.compteRepository = compteRepository;
        this.auditRepository = auditRepository;
    }

    // Historique récent des opérations — vue globale
    @GetMapping("/transactions/recent")
    public List<Map<String, Object>> recentTransactions(@RequestParam(defaultValue = "10") int size) {
        Pageable p = PageRequest.of(0, size);
        // Pas d'index global par date : on récupère toutes les opérations puis on trie — acceptable pour petits volumes
        List<Operation> ops = operationRepository.findAll();
        ops.sort((a,b) -> b.getDateOp().compareTo(a.getDateOp()));
        return ops.stream().limit(size).map(op -> {
            Map<String,Object> m = new HashMap<>();
            m.put("id", op.getId());
            m.put("client", op.getCompte()!=null && op.getCompte().getClient()!=null ? op.getCompte().getClient().getNom() : "-" );
            m.put("type", op.getType()!=null ? op.getType().name() : "");
            m.put("montant", op.getMontant());
            m.put("statut", "COMPLETÉ");
            m.put("date", op.getDateOp());
            return m;
        }).collect(Collectors.toList());
    }

    // Répartition des comptes par type
    @GetMapping("/accounts/distribution")
    public Map<String, Long> accountDistribution() {
        List<CompteBancaire> comptes = compteRepository.findAll();
        Map<String, Long> map = new HashMap<>();
        for (CompteBancaire c : comptes) {
            String t = c.getClass().getSimpleName();
            // Conversion vers des libellés lisibles
            if (t.contains("Courant")) t = "Compte Courant";
            else if (t.contains("Epargne")) t = "Compte Épargne";
            else t = "Autre";
            map.put(t, map.getOrDefault(t, 0L) + 1);
        }
        return map;
    }

    // Actions en attente (heuristiques simples)
    @GetMapping("/pending/actions")
    public Map<String, Integer> pendingActions() {
        Map<String, Integer> m = new HashMap<>();
        // approbations en attente - valeur factice (0)
        m.put("pendingApprovals", 0);
        // opérations importantes (> 10000) des 30 derniers jours
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -30);
        Date cutoff = cal.getTime();
        int large = (int) operationRepository.findAll().stream().filter(op -> op.getDateOp()!=null && op.getDateOp().after(cutoff) && op.getMontant()>10000).count();
        m.put("pendingLargeOperations", large);
        return m;
    }

    // Liste du journal d'audit
    @GetMapping("/admin/audit")
    public List<AdminAudit> getAudit(@RequestParam(defaultValue = "20") int size) {
        Pageable p = PageRequest.of(0, Math.max(1, size));
        return auditRepository.findAllByOrderByActionDateDesc(p).getContent();
    }

    // Enregistrer une entrée d'audit simple (appelable depuis d'autres contrôleurs)
    @PostMapping("/admin/audit")
    public AdminAudit createAudit(@RequestBody Map<String,String> body) {
        AdminAudit a = new AdminAudit();
        a.setUsername(body.getOrDefault("username","system"));
        a.setAction(body.getOrDefault("action","unknown"));
        a.setActionDate(new Date());
        return auditRepository.save(a);
    }

    // Export des transactions récentes au format CSV ou PDF
    @GetMapping("/export/transactions")
    public ResponseEntity<InputStreamResource> exportTransactions(@RequestParam(defaultValue = "csv") String format,
                                                                  @RequestParam(defaultValue = "10") int size) throws Exception {
        List<Map<String,Object>> rows = recentTransactions(size);
        if ("pdf".equalsIgnoreCase(format)) {
            // Génération PDF simple avec OpenPDF
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            com.lowagie.text.Document document = new com.lowagie.text.Document();
            com.lowagie.text.pdf.PdfWriter.getInstance(document, baos);
            document.open();
            document.add(new com.lowagie.text.Paragraph("Transactions Récentes"));
            document.add(new com.lowagie.text.Paragraph(" "));
            com.lowagie.text.pdf.PdfPTable table = new com.lowagie.text.pdf.PdfPTable(6);
            table.addCell("ID Transaction");
            table.addCell("Client");
            table.addCell("Type");
            table.addCell("Montant");
            table.addCell("Statut");
            table.addCell("Date");
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            for (Map<String,Object> r : rows) {
                table.addCell(String.valueOf(r.get("id")));
                table.addCell(String.valueOf(r.get("client")));
                table.addCell(String.valueOf(r.get("type")));
                table.addCell(String.valueOf(r.get("montant")));
                table.addCell(String.valueOf(r.get("statut")));
                Object d = r.get("date");
                table.addCell(d instanceof Date ? fmt.format((Date)d) : String.valueOf(d));
            }
            document.add(table);
            document.close();
            ByteArrayInputStream bis = new ByteArrayInputStream(baos.toByteArray());
            String filename = "transactions_recentes.pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(new InputStreamResource(bis));
        } else {
            String csv = buildCsvFromList(rows, Arrays.asList("id","client","type","montant","statut","date"));
            ByteArrayInputStream bis = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
            String filename = "transactions_recentes.csv";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .body(new InputStreamResource(bis));
        }
    }

    // Export des statistiques du tableau de bord au format CSV ou PDF
    @GetMapping("/export/dashboard")
    public ResponseEntity<InputStreamResource> exportDashboard(@RequestParam(defaultValue = "MONTH") String period,
                                                               @RequestParam(defaultValue = "csv") String format) throws Exception {
        Map<String, Long> dist = accountDistribution();
        long comptesCourant = dist.getOrDefault("Compte Courant", 0L);
        long comptesEpargne = dist.getOrDefault("Compte Épargne", 0L);
        long totalComptes = dist.values().stream().mapToLong(Long::longValue).sum();
        double soldeTotal = compteRepository.findAll().stream().mapToDouble(c->c.getSolde()).sum();
        long totalClients = compteRepository.findAll().stream().map(c->c.getClient()!=null?c.getClient().getId():null).filter(Objects::nonNull).distinct().count();

        if ("pdf".equalsIgnoreCase(format)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            com.lowagie.text.Document document = new com.lowagie.text.Document();
            com.lowagie.text.pdf.PdfWriter.getInstance(document, baos);
            document.open();
            document.add(new com.lowagie.text.Paragraph("Tableau de bord - Statistiques"));
            document.add(new com.lowagie.text.Paragraph("Période: " + period));
            document.add(new com.lowagie.text.Paragraph(" "));
            com.lowagie.text.Paragraph p = new com.lowagie.text.Paragraph();
            p.add("Total Clients: " + totalClients + "\n");
            p.add("Total Comptes: " + totalComptes + "\n");
            p.add("Comptes Courant: " + comptesCourant + "\n");
            p.add("Comptes Épargne: " + comptesEpargne + "\n");
            p.add("Solde Total: " + soldeTotal + "\n");
            document.add(p);
            document.close();
            ByteArrayInputStream bis = new ByteArrayInputStream(baos.toByteArray());
            String filename = "dashboard_stats_" + period.toLowerCase() + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(new InputStreamResource(bis));
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("Période; ").append(period).append('\n');
            sb.append("Total Clients; ").append(totalClients).append('\n');
            sb.append("Total Comptes; ").append(totalComptes).append('\n');
            sb.append("Comptes Courant; ").append(comptesCourant).append('\n');
            sb.append("Comptes Épargne; ").append(comptesEpargne).append('\n');
            sb.append("Solde Total; ").append(soldeTotal).append('\n');
            ByteArrayInputStream bis = new ByteArrayInputStream(sb.toString().getBytes(StandardCharsets.UTF_8));
            String filename = "dashboard_stats_" + period.toLowerCase() + ".csv";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .body(new InputStreamResource(bis));
        }
    }

    private String buildCsvFromList(List<Map<String,Object>> rows, List<String> columns) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(";", columns)).append('\n');
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (Map<String,Object> r : rows) {
            for (int i=0;i<columns.size();i++){
                Object v = r.get(columns.get(i));
                if (v instanceof Date) v = fmt.format((Date)v);
                sb.append(v!=null ? v.toString() : "");
                if (i<columns.size()-1) sb.append(";");
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
