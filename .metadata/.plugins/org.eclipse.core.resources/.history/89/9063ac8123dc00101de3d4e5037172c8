package com.glassshop.ai.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.glassshop.ai.dto.StockUpdateRequest;
import com.glassshop.ai.entity.Glass;
import com.glassshop.ai.entity.Stock;
import com.glassshop.ai.repository.GlassRepository;
import com.glassshop.ai.repository.StockRepository;

@Service
public class StockService {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private GlassRepository glassRepository;
    
    @Autowired
    private EmailService emailService;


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
}
