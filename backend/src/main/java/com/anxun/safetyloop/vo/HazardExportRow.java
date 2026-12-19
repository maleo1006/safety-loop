package com.anxun.safetyloop.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 隐患台账导出的行对象。
 * EasyExcel 靠 @ExcelProperty 的 value 决定表头文字，改表头只改这里。
 * 注意：行对象不要复用 HazardVO —— 导出字段和接口字段的演进节奏不一样，
 * 混用会导致"改接口把 Excel 模板改了"。
 */
@Data
@ColumnWidth(20)
public class HazardExportRow {

    @ExcelProperty("隐患单号")
    private String hazardNo;

    @ExcelProperty("类型")
    private String hazardTypeName;

    @ExcelProperty("等级")
    private String levelName;

    @ExcelProperty("状态")
    private String statusName;

    @ExcelProperty("简述")
    @ColumnWidth(50)
    private String title;

    @ExcelProperty("上报人")
    private String reportUserName;

    @ExcelProperty("上报时间")
    private LocalDateTime reportTime;

    @ExcelProperty("整改班组")
    private String assigneeTeamName;

    @ExcelProperty("班组长")
    private String assigneeUserName;

    @ExcelProperty("整改期限")
    private LocalDateTime deadline;

    @ExcelProperty("逾期")
    private String overdue;

    @ExcelProperty("闭环时间")
    private LocalDateTime closedTime;
}
