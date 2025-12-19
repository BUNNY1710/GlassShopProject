package com.glassshop.ai.service;

import java.time.LocalDateTime;
import java.util.List;

//import org.apache.tomcat.util.net.openssl.ciphers.Authentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;


import com.glassshop.ai.dto.StockUpdateRequest;
import com.glassshop.ai.entity.AuditLog;
import com.glassshop.ai.entity.Glass;
import com.glassshop.ai.entity.Stock;
import com.glassshop.ai.entity.StockHistory;
import com.glassshop.ai.repository.AuditLogRepository;
import com.glassshop.ai.repository.GlassRepository;
import com.glassshop.ai.repository.StockHistoryRepository;
import com.glassshop.ai.repository.StockRepository;

@Service
public class StockService {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private GlassRepository glassRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private StockHistoryRepository historyRepository;
    
    @Autowired
    private AuditLogRepository auditLogRepository;


    /* ===============================
       LOW STOCK
       =============================== */
    public String getLowStockData() {
        List<Stock> stocks = stockRepository.findLowStock();

        if (stocks.isEmpty()) {
            return "No glass is currently low in stock.";
        }

        StringBuilder sb = new StringBuilder();
        for (Stock s : stocks) {
            if (s.getGlass() == null) continue; // safety

            sb.append("Glass Type: ")
              .append(s.getGlass().getType())
              .append(", Thickness: ")
              .append(s.getGlass().getThickness())
              .append("mm, Available: ")
              .append(s.getQuantity())
              .append("\n");
        }
        return sb.toString();
    }

    /* ===============================
       AVAILABLE STOCK BY TYPE
       =============================== */
    public String getAvailableStock(String glassType) {

        List<Stock> stocks;

        // ✅ If no glass type selected → show all stock
        if (glassType == null || glassType.isEmpty()) {
            stocks = stockRepository.findAll();

            if (stocks.isEmpty()) {
                return "No stock available.";
            }

            StringBuilder sb = new StringBuilder("📦 Available stock (all types):\n");

            for (Stock s : stocks) {
                if (s.getGlass() == null) continue;

                sb.append("Glass: ")
                  .append(s.getGlass().getType())
                  .append(", Stand: ")
                  .append(s.getStandNo())
                  .append(", Thickness: ")
                  .append(s.getGlass().getThickness())
                  .append("mm, Available: ")
                  .append(s.getQuantity())
                  .append("\n");
            }

            return sb.toString();
        }

        // ✅ If glass type selected → filter by type
        stocks = stockRepository.findByGlass_Type(glassType);

        if (stocks.isEmpty()) {
            return "No stock available for glass type: " + glassType;
        }

        StringBuilder sb = new StringBuilder(
                "✅ Available stock for " + glassType + " glass:\n");

        for (Stock s : stocks) {
            if (s.getGlass() == null) continue;

            sb.append("Stand: ")
              .append(s.getStandNo())
              .append(", Thickness: ")
              .append(s.getGlass().getThickness())
              .append("mm, Available: ")
              .append(s.getQuantity())
              .append("\n");
        }

        return sb.toString();
    }

    /* ===============================
       ADD / REMOVE STOCK (CRITICAL FIX)
       =============================== */
    public String updateStock(StockUpdateRequest request) {

    	    System.out.println("===== STOCK UPDATE REQUEST =====");
    	    System.out.println("GlassType: " + request.getGlassType());
    	    System.out.println("StandNo: " + request.getStandNo());
    	    System.out.println("Qty: " + request.getQuantity());
    	    System.out.println("Height: " + request.getHeight());
    	    System.out.println("Width: " + request.getWidth());
    	    System.out.println("Unit: " + request.getUnit());


        // ✅ 1. Resolve thickness from glassType (5MM → 5)
        int thickness;
        try {
            thickness = Integer.parseInt(
                request.getGlassType().replace("MM", "")
            );
        } catch (Exception e) {
            return "❌ Invalid glass type format";
        }

        // ✅ 2. Find or create Glass
        Glass glass = glassRepository.findByType(request.getGlassType());

        if (glass == null) {
            glass = new Glass();
            glass.setType(request.getGlassType());
        }

        // ✅ 3. Set ALL glass fields
        glass.setThickness(thickness);
        glass.setHeight(request.getHeight());
        glass.setWidth(request.getWidth());
        glass.setUnit(request.getUnit());

        glass = glassRepository.save(glass);

        // ✅ 4. Find stock for stand + glass
        Stock stock = stockRepository
            .findByGlass_Id(glass.getId())
            .orElse(null);

        if (stock == null && "REMOVE".equalsIgnoreCase(request.getAction())) {
            return "❌ Cannot remove stock. No stock exists for this stand.";
        }

        if (stock == null) {
            stock = new Stock();
            stock.setGlass(glass);
            stock.setStandNo(request.getStandNo());
            stock.setQuantity(0);
            stock.setMinQuantity(5);
        }

        // ✅ 5. ADD / REMOVE logic
        if ("ADD".equalsIgnoreCase(request.getAction())) {
            stock.setQuantity(stock.getQuantity() + request.getQuantity());
        } 
        else if ("REMOVE".equalsIgnoreCase(request.getAction())) {
            if (stock.getQuantity() < request.getQuantity()) {
                return "❌ Not enough stock to remove.";
            }
            stock.setQuantity(stock.getQuantity() - request.getQuantity());
        }

        stockRepository.save(stock);
        
        Authentication auth =
        	    SecurityContextHolder.getContext().getAuthentication();

        	String username = "UNKNOWN";
        	String role = "UNKNOWN";
        	
        	System.out.println("===== AUTH DEBUG =====");
        	System.out.println("AUTH OBJECT: " + auth);

        	if (auth != null) {
        	    System.out.println("USERNAME: " + auth.getName());
        	    System.out.println("ROLES: " + auth.getAuthorities());
        	}

        	if (auth != null) {
        	    username = auth.getName();
        	    role = auth.getAuthorities()
        	        .iterator()
        	        .next()
        	        .getAuthority();
        	}

        	AuditLog log = new AuditLog();
        log.setUsername(username);
        log.setRole(role);
        log.setAction(request.getAction());
        log.setGlassType(glass.getType());
        log.setQuantity(request.getQuantity());
        log.setStandNo(request.getStandNo());

        // ✅ REQUIRED FOR DASHBOARD CARD
        log.setHeight(request.getHeight());
        log.setWidth(request.getWidth());
        log.setUnit(request.getUnit());

        log.setTimestamp(LocalDateTime.now());

        auditLogRepository.save(log);

        /* ===============================
           STOCK HISTORY (UNDO)
           =============================== */
        StockHistory history = new StockHistory();
        history.setGlassId(glass.getId());
        history.setStandNo(stock.getStandNo());
        history.setQuantity(request.getQuantity());
        history.setAction(request.getAction());

        historyRepository.save(history);


        // 🚨 Low stock email (non-blocking)
        if (stock.getQuantity() < stock.getMinQuantity()) {
            try {
                emailService.sendLowStockAlert(
                    "LOW STOCK ALERT\n\n" +
                    "Glass Type: " + glass.getType() + "\n" +
                    "Stand No: " + stock.getStandNo() + "\n" +
                    "Quantity: " + stock.getQuantity()
                );
            } catch (Exception e) {
                System.err.println("⚠️ Email failed: " + e.getMessage());
            }
        }

        return "✅ Stock updated successfully.";
    }


    /* ===============================
       ALL STOCK (DASHBOARD)
       =============================== */
    public List<Stock> getAllStock() {
        return stockRepository.findAll();
    }

    /* ===============================
       OVER STOCK (OPTIONAL)
       =============================== */
    public String getOverStockData() {
        return "Overstocked glass items are available. Consider reducing orders.";
    }
    
    public String undoLastAction() {

        StockHistory last = historyRepository.findTopByOrderByCreatedAtDesc();

        if (last == null) {
            return "❌ No action to undo";
        }

        Stock stock = stockRepository
            .findByGlass_Id(last.getGlassId())
            .orElse(null);

        if (stock == null) {
            return "❌ Stock not found for undo";
        }

        if ("ADD".equalsIgnoreCase(last.getAction())) {
            // undo ADD → REMOVE
            if (stock.getQuantity() < last.getQuantity()) {
                return "❌ Cannot undo. Stock already changed.";
            }
            stock.setQuantity(stock.getQuantity() - last.getQuantity());
        } 
        else if ("REMOVE".equalsIgnoreCase(last.getAction())) {
            // undo REMOVE → ADD
            stock.setQuantity(stock.getQuantity() + last.getQuantity());
        }

        stockRepository.save(stock);
        historyRepository.delete(last);

        return "✅ Last action undone successfully";
    }

}
//
//package com.glassshop.ai.service;
//
//import java.time.LocalDateTime;
//import java.util.List;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.stereotype.Service;
//
//import com.glassshop.ai.dto.StockUpdateRequest;
//import com.glassshop.ai.entity.AuditLog;
//import com.glassshop.ai.entity.Glass;
//import com.glassshop.ai.entity.Stock;
//import com.glassshop.ai.entity.StockHistory;
//import com.glassshop.ai.repository.AuditLogRepository;
//import com.glassshop.ai.repository.GlassRepository;
//import com.glassshop.ai.repository.StockHistoryRepository;
//import com.glassshop.ai.repository.StockRepository;
//
//@Service
//public class StockService {
//
//    @Autowired
//    private StockRepository stockRepository;
//
//    @Autowired
//    private GlassRepository glassRepository;
//
//    @Autowired
//    private EmailService emailService;
//
//    @Autowired
//    private StockHistoryRepository historyRepository;
//
//    @Autowired
//    private AuditLogRepository auditLogRepository;
//
//    /* ===============================
//       ADD / REMOVE STOCK
//       =============================== */
//    public String updateStock(StockUpdateRequest request) {
//
//        // 🔐 Logged-in user
//        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
//
//        String username = "SYSTEM";
//        String role = "UNKNOWN";
//
//        if (auth != null && auth.isAuthenticated()) {
//            username = auth.getName();
//            role = auth.getAuthorities()
//                       .iterator()
//                       .next()
//                       .getAuthority()
//                       .replace("ROLE_", ""); // ADMIN / STAFF
//        }
//
//        /* ===============================
//           GLASS
//           =============================== */
//        int thickness;
//        try {
//            thickness = Integer.parseInt(
//                request.getGlassType().replace("MM", "")
//            );
//        } catch (Exception e) {
//            return "❌ Invalid glass type format";
//        }
//
//        Glass glass = glassRepository.findByType(request.getGlassType());
//
//        if (glass == null) {
//            glass = new Glass();
//            glass.setType(request.getGlassType());
//        }
//
//        glass.setThickness(thickness);
//        glass.setHeight(request.getHeight());
//        glass.setWidth(request.getWidth());
//        glass.setUnit(request.getUnit());
//
//        glass = glassRepository.save(glass);
//
//        /* ===============================
//           STOCK (glass + stand)
//           =============================== */
//        Stock stock = stockRepository
//                .findByGlass_Id(glass.getId())
//                .orElse(null);
//
//        if (stock == null && "REMOVE".equalsIgnoreCase(request.getAction())) {
//            return "❌ Cannot remove stock. No stock exists.";
//        }
//
//        if (stock == null) {
//            stock = new Stock();
//            stock.setGlass(glass);
//            stock.setStandNo(request.getStandNo());
//            stock.setQuantity(0);
//            stock.setMinQuantity(5);
//        }
//
//        if ("ADD".equalsIgnoreCase(request.getAction())) {
//            stock.setQuantity(stock.getQuantity() + request.getQuantity());
//        } else if ("REMOVE".equalsIgnoreCase(request.getAction())) {
//            if (stock.getQuantity() < request.getQuantity()) {
//                return "❌ Not enough stock to remove";
//            }
//            stock.setQuantity(stock.getQuantity() - request.getQuantity());
//        }
//
//        stockRepository.save(stock);
//
//        /* ===============================
//           AUDIT LOG (🔥 IMPORTANT)
//           =============================== */
//        AuditLog log = new AuditLog();
//        log.setUsername(username);
//        log.setRole(role);
//        log.setAction(request.getAction());
//        log.setGlassType(glass.getType());
//        log.setQuantity(request.getQuantity());
//        log.setStandNo(request.getStandNo());
//
//        // ✅ REQUIRED FOR DASHBOARD CARD
//        log.setHeight(request.getHeight());
//        log.setWidth(request.getWidth());
//        log.setUnit(request.getUnit());
//
//        log.setTimestamp(LocalDateTime.now());
//
//        auditLogRepository.save(log);
//
//        /* ===============================
//           STOCK HISTORY (UNDO)
//           =============================== */
//        StockHistory history = new StockHistory();
//        history.setGlassId(glass.getId());
//        history.setStandNo(stock.getStandNo());
//        history.setQuantity(request.getQuantity());
//        history.setAction(request.getAction());
//
//        historyRepository.save(history);
//
//        /* ===============================
//           LOW STOCK EMAIL
//           =============================== */
//        if (stock.getQuantity() < stock.getMinQuantity()) {
//            try {
//                emailService.sendLowStockAlert(
//                        "LOW STOCK ALERT\n\n" +
//                        "Glass: " + glass.getType() + "\n" +
//                        "Stand: " + stock.getStandNo() + "\n" +
//                        "Qty: " + stock.getQuantity()
//                );
//            } catch (Exception e) {
//                System.err.println("⚠ Email failed: " + e.getMessage());
//            }
//        }
//
//        return "✅ Stock updated successfully";
//    }
//
//    /* ===============================
//       ALL STOCK
//       =============================== */
//    public List<Stock> getAllStock() {
//        return stockRepository.findAll();
//    }
//
//    /* ===============================
//       UNDO LAST ACTION
//       =============================== */
//    public String undoLastAction() {
//
//        StockHistory last = historyRepository.findTopByOrderByCreatedAtDesc();
//
//        if (last == null) {
//            return "❌ No action to undo";
//        }
//
//        Stock stock = stockRepository
//                .findByGlass_Id(last.getGlassId())
//                .orElse(null);
//
//        if (stock == null) {
//            return "❌ Stock not found";
//        }
//
//        if ("ADD".equalsIgnoreCase(last.getAction())) {
//            stock.setQuantity(stock.getQuantity() - last.getQuantity());
//        } else {
//            stock.setQuantity(stock.getQuantity() + last.getQuantity());
//        }
//
//        stockRepository.save(stock);
//        historyRepository.delete(last);
//
//        return "✅ Last action undone";
//    }
//}
