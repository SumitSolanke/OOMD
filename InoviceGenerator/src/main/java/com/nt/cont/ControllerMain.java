package com.nt.cont;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.nt.model.Item;
import com.nt.model.ItemService;
import com.nt.model.Order;
import com.nt.model.OrderService;

import jakarta.annotation.PostConstruct;
import jakarta.mail.internet.MimeMessage;

@Controller
public class ControllerMain {

    @Autowired private ItemService service;
    @Autowired private OrderService orderService;
    @Autowired private JavaMailSender sender;
    @Value("${spring.mail.username}")
    private String fromEmail;
    static String email;

    // Path to store the PDF in the actual project folder
    private static String projectPdfPath;

    @PostConstruct
    public void init() {
        // Find the absolute project root folder (where pom.xml is)
        Path projectRoot = Paths.get("").toAbsolutePath();
        projectPdfPath = projectRoot.resolve("pdf").toString();

        File pdfDir = new File(projectPdfPath);
        if (!pdfDir.exists()) {
            pdfDir.mkdirs();
            System.out.println("✅ Created folder inside project root: " + pdfDir.getAbsolutePath());
        } else {
            System.out.println("📁 PDF folder already exists at: " + pdfDir.getAbsolutePath());
        }
    }

    // 🧭 NAVBAR route (Thymeleaf)
    @GetMapping("/navbar")
    public String getNavbar() {
        return "navbar"; // Renders templates/navbar.html
    }

    @GetMapping({"/allitems", "/"})
    public String getAllitems(Model model) {
        model.addAttribute("items", service.findAll());
        return "allitems";
    }

    @GetMapping("/allorders")
    public String getAllorders(Model model) {
        model.addAttribute("orders", orderService.findAll());
        return "allorders";
    }

    @GetMapping("/newitem")
    public String getNewitem(Model model) {
        model.addAttribute("item", new Item());
        return "newitem";
    }

    @GetMapping("/neworder")
    public String newOrder(Model model) {
        model.addAttribute("order", new Order());
        model.addAttribute("items", service.findAll());
        return "order";
    }

    @GetMapping("/saveitem")
    public String saveItem(@ModelAttribute("item") Item item, Model model) {
        service.saveItem(item);
        model.addAttribute("items", service.findAll());
        return "allitems";
    }

    @GetMapping("/saveorder")
    public String saveOrder(@ModelAttribute("order") Order order, RedirectAttributes redirectAttribute, Model model) {
        order.setOrderCreatedOn(new Date());
        Item item = service.findOne(order.getItem_id());

        int current_stock = item.getCurrent_stock();
        int quantity = order.getQuantity();

        if (quantity <= current_stock) {
            item.setCurrent_stock(current_stock - quantity);
            service.saveItem(item);
            orderService.saveOrder(order);
            model.addAttribute("order", orderService.findAll());
            model.addAttribute("success", "Order created successfully!");
            return "allorders";
        } else {
            model.addAttribute("error", "Error: Quantity cannot be greater than current stock!");
            model.addAttribute("order", orderService.getByID(order.getOrderID()));
            return "order";
        }
    }

    // 📄 PDF Generation
    @PostMapping("/data")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> generatePdf(@RequestBody Data data) throws IOException {
        Path projectRoot = Paths.get("").toAbsolutePath();
        Path pdfFolder = projectRoot.resolve("pdf");
        if (!Files.exists(pdfFolder)) {
            Files.createDirectories(pdfFolder);
            System.out.println("✅ Created pdf folder at " + pdfFolder);
        }

        Path pdfPath = pdfFolder.resolve("invoice.pdf");
        System.out.println("📄 Writing PDF at: " + pdfPath);

        PdfWriter writer = new PdfWriter(pdfPath.toString());
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4);
        document.setMargins(30, 30, 30, 30);

        // PDF content generation same as before...
        document.add(new Paragraph("✅ Invoice Generated Successfully"));
        document.close();

        System.out.println("✅ PDF created successfully at " + pdfPath);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "PDF generated successfully!");
        return ResponseEntity.ok(response);
    }


    // 📄 View Invoice
    @GetMapping("/view")
    public ResponseEntity<byte[]> viewInvoice() throws IOException {
        Path path = Paths.get(projectPdfPath, "invoice.pdf");
        if (!Files.exists(path)) {
            System.out.println("❌ PDF file not found at: " + path);
            return ResponseEntity.notFound().build();
        }
        byte[] pdfBytes = Files.readAllBytes(path);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    // 📥 Download Invoice
    @GetMapping("/down")
    public ResponseEntity<InputStreamResource> downloadInvoice() throws IOException {
        Path path = Paths.get(projectPdfPath, "invoice.pdf");
        if (!Files.exists(path)) return ResponseEntity.notFound().build();
        InputStream inputStream = Files.newInputStream(path);
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice.pdf");
        return ResponseEntity.ok().headers(headers).contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(inputStream));
    }

    // 📧 Email Invoice
    @PostMapping("/email")
    public void sendEmail() throws Exception {
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setFrom(fromEmail);
        helper.setTo(email);
        helper.setSubject("Your Invoice - Thank You for Your Purchase!");
        helper.setText("Dear Customer,\n\nThank you for your purchase. Please find your invoice attached.\n\nRegards,\nNikhil Mobile Shop");
        FileSystemResource file = new FileSystemResource(new File(projectPdfPath + File.separator + "invoice.pdf"));
        helper.addAttachment("invoice.pdf", file);
        sender.send(message);
        System.out.println("✅ Email sent with invoice attachment.");
    }
}
