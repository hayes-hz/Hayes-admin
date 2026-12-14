package com.suqian.hayes.common;

import cn.idev.excel.FastExcel;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 通用 Excel 导出：给表头和行数据，不依赖 VO。
 * 用法：ExcelUtil.write(response, "用户列表", "用户", List.of("ID","用户名"), rows);
 */
public final class ExcelUtil {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private ExcelUtil() {
    }

    public static void write(HttpServletResponse response, String fileName, String sheetName,
                             List<String> headers, List<List<Object>> rows) throws IOException {
        response.setContentType(XLSX);
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + encoded + ".xlsx");

        List<List<String>> head = headers.stream().map(List::of).toList();
        FastExcel.write(response.getOutputStream())
                .head(head)
                .sheet(sheetName)
                .doWrite(rows);
    }
}
