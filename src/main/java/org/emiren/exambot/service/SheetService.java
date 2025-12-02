package org.emiren.exambot.service;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.emiren.exambot.model.Test;

public interface SheetService {
    void readFile(XSSFWorkbook workbook, Test test);
    Workbook generateReport();
}
