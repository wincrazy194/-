package com.hydro.order.service.impl;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.hydro.order.entity.BizOrderNodeLog;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.core.OrderStateMachine;
import com.hydro.order.mapper.BizTransportOrderMapper;
import com.hydro.order.service.ContractPdfService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ContractPdfServiceImpl implements ContractPdfService {

    private static final Logger log = LoggerFactory.getLogger(ContractPdfServiceImpl.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Value("${hydro.contract.output-dir:#{systemProperties['user.home']}/hydro-contracts}")
    private String outputDir;

    @Autowired
    private BizTransportOrderMapper orderMapper;

    @PostConstruct
    public void init() throws Exception {
        Path dir = Paths.get(outputDir);
        Files.createDirectories(dir);
        log.info("【电子合同】 PDF 输出目录: {}", dir.toAbsolutePath());
    }

    @Override
    public String generateContract(BizTransportOrder order) {
        String fileName = "contract_" + order.getOrderNo() + ".pdf";
        File pdfFile = new File(outputDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(document, fos);

            document.addTitle("氢储运平台电子运单合同");
            document.addAuthor("hydro-platform");
            document.addCreator("hydro-platform v1.0");

            document.open();

            BaseFont chineseFont = loadChineseFont();

            // Title
            Font titleFont = new Font(chineseFont, 22, Font.BOLD);
            Paragraph title = new Paragraph("氢能货物运单电子合同", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10);
            document.add(title);

            // Contract No / Timestamp
            String contractNo = "HT-" + order.getOrderNo();
            String genTime = java.time.LocalDateTime.now().format(DT_FMT);
            Font infoFont = new Font(chineseFont, 10, Font.NORMAL);
            Paragraph info = new Paragraph("合同编号：" + contractNo + "    生成时间：" + genTime, infoFont);
            info.setAlignment(Element.ALIGN_CENTER);
            info.setSpacingAfter(20);
            document.add(info);

            // Divider line
            Paragraph divider = new Paragraph("────────────────────────────────────",
                    new Font(chineseFont, 8, Font.NORMAL, Color.GRAY));
            divider.setAlignment(Element.ALIGN_CENTER);
            divider.setSpacingAfter(15);
            document.add(divider);

            // Contract body
            Font bodyFont = new Font(chineseFont, 12, Font.NORMAL);
            Font labelFont = new Font(chineseFont, 12, Font.BOLD);

            addField(document, "运单编号", order.getOrderNo(), labelFont, bodyFont);
            addField(document, "租户编号", order.getTenantId() != null ? order.getTenantId().toString() : "-", labelFont, bodyFont);
            addField(document, "货物描述", order.getCargoDesc() != null ? order.getCargoDesc() : "氢能货物", labelFont, bodyFont);
            addField(document, "货物重量", order.getCargoWeight() != null ? order.getCargoWeight() + " kg" : "-", labelFont, bodyFont);
            addField(document, "订单金额", order.getTotalFee() != null ? "\u00A5" + order.getTotalFee() + " 元" : "-", labelFont, bodyFont);
            addField(document, "司机编号", order.getDriverUserId() != null ? order.getDriverUserId().toString() : "-", labelFont, bodyFont);
            addField(document, "车辆编号", order.getVehicleId() != null ? order.getVehicleId().toString() : "-", labelFont, bodyFont);
            addField(document, "创建时间", order.getCreateTime() != null ? order.getCreateTime().format(DT_FMT) : "-", labelFont, bodyFont);
            addField(document, "完结时间", order.getUpdateTime() != null ? order.getUpdateTime().format(DT_FMT) : "-", labelFont, bodyFont);

            document.add(new Paragraph("\n"));

            // Anti-counterfeit clause
            Font clauseFont = new Font(chineseFont, 10, Font.NORMAL);
            Paragraph clause = new Paragraph(
                    "【防伪声明】本合同由氢储运管理平台自动生成，含防伪水印及哈希校验值。"
                    + "合同签署及运输全程节点打卡记录已存证，可通过平台验证真伪。"
                    + "本合同自订单完结签收之时起生效，具有法律效力。\n\n"
                    + "哈希校验：" + calcHash(order) + "\n\n"
                    + "本文件为系统自动生成的电子合同，无需手写签章。",
                    clauseFont);
            document.add(clause);

            // Watermark page event
            writer.setPageEvent(new WatermarkPageEvent(chineseFont, contractNo));

            document.close();
            writer.close();

            log.info("【电子合同】 合同已生成: {}", pdfFile.getAbsolutePath());
            return pdfFile.getAbsolutePath();

        } catch (Exception e) {
            log.error("【电子合同】 生成失败: {}", e.getMessage(), e);
            throw new RuntimeException("电子合同生成失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String getContractPath(Long orderId) {
        BizTransportOrder order = orderMapper.selectById(orderId);
        if (order == null || order.getOrderNo() == null) {
            return null;
        }
        return getContractPathByOrderNo(order.getOrderNo());
    }

    public String getContractPathByOrderNo(String orderNo) {
        String fileName = "contract_" + orderNo + ".pdf";
        File file = new File(outputDir, fileName);
        return file.exists() ? file.getAbsolutePath() : null;
    }

    @Override
    public String generateReceipt(BizTransportOrder order, List<BizOrderNodeLog> nodeLogs) {
        String fileName = "receipt_" + order.getOrderNo() + ".pdf";
        File pdfFile = new File(outputDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            // Use landscape for timeline table
            Document document = new Document(PageSize.A4.rotate(), 40, 40, 40, 40);
            PdfWriter writer = PdfWriter.getInstance(document, fos);

            document.addTitle("氢储运平台电子回单");
            document.addAuthor("hydro-platform");
            document.addCreator("hydro-platform v1.0");

            document.open();

            BaseFont chineseFont = loadChineseFont();
            String receiptNo = "HD-" + order.getOrderNo();
            String genTime = java.time.LocalDateTime.now().format(DT_FMT);

            // Title
            Font titleFont = new Font(chineseFont, 22, Font.BOLD);
            Paragraph title = new Paragraph("运输执行电子回单", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);

            // Receipt info
            Font infoFont = new Font(chineseFont, 10, Font.NORMAL);
            Paragraph info = new Paragraph("回单编号：" + receiptNo + "    生成时间：" + genTime, infoFont);
            info.setAlignment(Element.ALIGN_CENTER);
            info.setSpacingAfter(15);
            document.add(info);

            Font labelFont = new Font(chineseFont, 11, Font.BOLD);
            Font bodyFont = new Font(chineseFont, 11, Font.NORMAL);

            addField(document, "运单编号", order.getOrderNo(), labelFont, bodyFont);
            addField(document, "司机编号", order.getDriverUserId() != null ? order.getDriverUserId().toString() : "-", labelFont, bodyFont);
            addField(document, "车辆编号", order.getVehicleId() != null ? order.getVehicleId().toString() : "-", labelFont, bodyFont);
            addField(document, "货物描述", order.getCargoDesc() != null ? order.getCargoDesc() : "氢能货物", labelFont, bodyFont);
            addField(document, "货物重量", order.getCargoWeight() != null ? order.getCargoWeight() + " kg" : "-", labelFont, bodyFont);
            addField(document, "订单金额", order.getTotalFee() != null ? "\u00A5" + order.getTotalFee() + " 元" : "-", labelFont, bodyFont);
            addField(document, "创建时间", order.getCreateTime() != null ? order.getCreateTime().format(DT_FMT) : "-", labelFont, bodyFont);
            addField(document, "完结时间", order.getUpdateTime() != null ? order.getUpdateTime().format(DT_FMT) : "-", labelFont, bodyFont);

            document.add(new Paragraph("\n"));

            // Node log timeline table
            Font tableHeaderFont = new Font(chineseFont, 10, Font.BOLD);
            Font tableBodyFont = new Font(chineseFont, 9, Font.NORMAL);

            Paragraph sectionTitle = new Paragraph("【运输节点时间轴】", new Font(chineseFont, 12, Font.BOLD));
            sectionTitle.setSpacingAfter(8);
            document.add(sectionTitle);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.5f, 2f, 2f, 2f, 1.5f});

            // Header row
            Color headerColor = new Color(230, 230, 230);
            addCell(table, "节点时间", tableHeaderFont, headerColor);
            addCell(table, "节点类型", tableHeaderFont, headerColor);
            addCell(table, "位置坐标", tableHeaderFont, headerColor);
            addCell(table, "执行人", tableHeaderFont, headerColor);
            addCell(table, "现场照片", tableHeaderFont, headerColor);

            // Data rows
            if (nodeLogs != null && !nodeLogs.isEmpty()) {
                for (BizOrderNodeLog node : nodeLogs) {
                    String nodeDesc = OrderStateMachine.describe(node.getNodeType());
                    addCell(table, node.getCreateTime() != null ? node.getCreateTime().format(DT_FMT) : "-", tableBodyFont, null);
                    addCell(table, nodeDesc, tableBodyFont, null);
                    addCell(table, node.getLocationLngLat() != null ? node.getLocationLngLat() : "-", tableBodyFont, null);
                    addCell(table, node.getExecutorUserId() != null ? node.getExecutorUserId().toString() : "-", tableBodyFont, null);
                    addCell(table, node.getSnapshotImgs() != null ? node.getSnapshotImgs() : "-", tableBodyFont, null);
                }
            } else {
                addCell(table, "暂无节点记录", tableBodyFont, null);
                addCell(table, "", tableBodyFont, null);
                addCell(table, "", tableBodyFont, null);
                addCell(table, "", tableBodyFont, null);
                addCell(table, "", tableBodyFont, null);
            }

            document.add(table);
            document.add(new Paragraph("\n"));

            // Signature area
            Paragraph sigSection = new Paragraph("【签收确认】", new Font(chineseFont, 12, Font.BOLD));
            sigSection.setSpacingAfter(10);
            document.add(sigSection);

            // Signature line
            Paragraph signInfo = new Paragraph(
                    "签收时间：" + genTime + "\n\n"
                    + "电子防伪签名：" + (order.getReceiptUrl() != null ? order.getReceiptUrl() : "系统自动签收") + "\n\n"
                    + "【防伪声明】本回单由氢储运管理平台自动生成，含防伪水印及哈希校验值。\n"
                    + "运输全程节点打卡记录已存证，可通过平台验证真伪。\n\n"
                    + "哈希校验：" + calcHash(order) + "\n\n"
                    + "本文件为系统自动生成的电子回单，具有法律效力。",
                    new Font(chineseFont, 10, Font.NORMAL));
            document.add(signInfo);

            // Watermark
            writer.setPageEvent(new WatermarkPageEvent(chineseFont, receiptNo));

            document.close();
            writer.close();

            log.info("【电子回单】 回单已生成: {}", pdfFile.getAbsolutePath());
            return pdfFile.getAbsolutePath();

        } catch (Exception e) {
            log.error("【电子回单】 生成失败: {}", e.getMessage(), e);
            throw new RuntimeException("电子回单生成失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String getReceiptPathByOrderNo(String orderNo) {
        String fileName = "receipt_" + orderNo + ".pdf";
        File file = new File(outputDir, fileName);
        return file.exists() ? file.getAbsolutePath() : null;
    }

    @Override
    public String getReceiptPath(Long orderId) {
        BizTransportOrder order = orderMapper.selectById(orderId);
        if (order == null || order.getOrderNo() == null) {
            return null;
        }
        return getReceiptPathByOrderNo(order.getOrderNo());
    }

    // --- Helpers ---

    private BaseFont loadChineseFont() throws Exception {
        String[] fontPaths = {
                "C:\\Windows\\Fonts\\simsun.ttc,0",       // Windows
                "C:\\Windows\\Fonts\\msyh.ttf",           // Windows
                "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc", // Linux
                "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc", // Linux/Noto
        };
        for (String path : fontPaths) {
            try {
                return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            } catch (Exception ignored) {
            }
        }
        try {
            return BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.EMBEDDED);
        } catch (Exception e) {
            log.warn("【电子合同】 无法加载中文字体，尝试 Helvetica 替代");
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.EMBEDDED);
        }
    }

    private void addField(Document doc, String label, String value, Font labelFont, Font bodyFont)
            throws DocumentException {
        Paragraph p = new Paragraph();
        p.add(new Phrase(label + "：", labelFont));
        p.add(new Phrase(value, bodyFont));
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private void addCell(PdfPTable table, String text, Font font, Color bgColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setMinimumHeight(25);
        if (bgColor != null) {
            cell.setBackgroundColor(bgColor);
        }
        table.addCell(cell);
    }

    private String calcHash(BizTransportOrder order) {
        try {
            String raw = order.getOrderNo() + "|" + order.getTenantId() + "|"
                    + order.getCargoWeight() + "|" + order.getTotalFee() + "|"
                    + order.getCreateTime() + "|" + order.getUpdateTime();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "N/A";
        }
    }

    /**
     * PDF page event: adds diagonal watermark on every page
     */
    static class WatermarkPageEvent extends PdfPageEventHelper {
        private final BaseFont font;
        private final String contractNo;

        WatermarkPageEvent(BaseFont font, String contractNo) {
            this.font = font;
            this.contractNo = contractNo;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContentUnder();
            canvas.saveState();
            canvas.setColorFill(new Color(200, 200, 200, 80));
            canvas.beginText();
            canvas.setFontAndSize(font, 36);
            canvas.showTextAligned(Element.ALIGN_CENTER,
                    "防伪水印 - " + contractNo,
                    297, 420, 45);
            canvas.showTextAligned(Element.ALIGN_CENTER,
                    "hydro-platform",
                    297, 380, 45);
            canvas.endText();
            canvas.restoreState();
        }
    }
}
