package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.LostItem;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Excel 导出服务
 * 将数据列表导出为 .xlsx 文件
 */
public class ExcelService
{
    private static final String EXPORT_DIR = "exports";

    public ExcelService()
    {
        File dir = new File(EXPORT_DIR);
        if (!dir.exists())
        {
            dir.mkdirs();
        }
    }

    /**
     * 导出数据为 Excel
     * @param headers 列标题列表
     * @param data 数据行列表，每行是一个 List<Object>
     * @param fileNamePrefix 文件名前缀（如 "lost_items"）
     * @return 生成的文件路径，失败返回 null
     */
    public String export(List<String> headers, List<List<Object>> data, String fileNamePrefix)
    {
        if (headers == null || headers.isEmpty() || data == null)
        {
            return null;
        }

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = fileNamePrefix + "_" + timestamp + ".xlsx";
        String filePath = EXPORT_DIR + File.separator + fileName;

        try (Workbook workbook = new XSSFWorkbook())
        {
            Sheet sheet = workbook.createSheet("数据");

            // 创建标题行
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++)
            {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
            }

            // 填充数据行
            int rowNum = 1;
            for (List<Object> rowData : data)
            {
                Row row = sheet.createRow(rowNum++);
                for (int i = 0; i < rowData.size(); i++)
                {
                    Object value = rowData.get(i);
                    Cell cell = row.createCell(i);
                    if (value == null)
                    {
                        cell.setCellValue("");
                    }
                    else if (value instanceof Number)
                    {
                        cell.setCellValue(((Number) value).doubleValue());
                    }
                    else if (value instanceof Boolean)
                    {
                        cell.setCellValue((Boolean) value);
                    }
                    else
                    {
                        cell.setCellValue(value.toString());
                    }
                }
            }

            // 自动列宽（限制最大宽度避免过宽）
            for (int i = 0; i < headers.size(); i++)
            {
                sheet.autoSizeColumn(i);
                if (sheet.getColumnWidth(i) > 18000)
                {
                    sheet.setColumnWidth(i, 18000);
                }
            }

            // 写入文件
            try (FileOutputStream fos = new FileOutputStream(filePath))
            {
                workbook.write(fos);
            }

            System.out.println("导出成功: " + filePath);
            return filePath;
        }
        catch (IOException e)
        {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 简化版：导出寻物列表
     * @param lostItems 寻物列表（使用之前查询的结果）
     * @return 文件路径
     */
    public String exportLostItems(List<LostItem> lostItems)
    {
        List<String> headers = Arrays.asList("ID", "物品名称", "分类", "丢失地点", "丢失时间", "发布者", "状态");
        List<List<Object>> data = new ArrayList<>();
        for (LostItem item : lostItems)
        {
            data.add(Arrays.asList(
                    item.getLostId(),
                    item.getItemName(),
                    item.getCategoryName() != null ? item.getCategoryName() : "未知",
                    item.getLostLocation(),
                    item.getLostTime() != null ? item.getLostTime() : "",
                    item.getUsername() != null ? item.getUsername() : "匿名",
                    item.getStatusText()
            ));
        }
        return export(headers, data, "lost_items");
    }

    /**
     * 简化版：导出招领列表
     */
    public String exportFoundItems(List<FoundItem> foundItems)
    {
        List<String> headers = Arrays.asList("ID", "物品名称", "分类", "捡拾地点", "暂存位置", "捡拾时间", "发布者", "状态");
        List<List<Object>> data = new ArrayList<>();
        for (FoundItem item : foundItems)
        {
            data.add(Arrays.asList(
                    item.getFoundId(),
                    item.getItemName(),
                    item.getCategoryName() != null ? item.getCategoryName() : "未知",
                    item.getFoundLocation(),
                    item.getStorageLocation() != null ? item.getStorageLocation() : "",
                    item.getFoundTime() != null ? item.getFoundTime() : "",
                    item.getUsername() != null ? item.getUsername() : "匿名",
                    item.getStatusText()
            ));
        }
        return export(headers, data, "found_items");
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        // 需要导入必要的类
        LostItemService lostService = new LostItemService();
        ExcelService service = new ExcelService();

        // 导出一条测试数据
        List<LostItem> allLost = lostService.findAll();
        if (!allLost.isEmpty())
        {
            String path = service.exportLostItems(allLost);
            if (path != null)
            {
                System.out.println("✅ 导出成功: " + path);
            }
            else
            {
                System.out.println("❌ 导出失败");
            }
        }
        else
        {
            System.out.println("⚠️ 没有寻物数据可导出");
        }
    }
}