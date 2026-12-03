/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package lk.ijse.disanayaka_store.model.tables;

/**
 *
 * @author ACER
 */
public class BackupLogTbl {
    private int logId;
    private String fileName;
    private String logDate;
    private String logTime;
    private String doneBy;
    private String status;

    public BackupLogTbl(int logId, String fileName, String logDate, String logTime, String doneBy, String status) {
        this.logId = logId;
        this.fileName = fileName;
        this.logDate = logDate;
        this.logTime = logTime;
        this.doneBy = doneBy;
        this.status = status;
    }

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getLogDate() {
        return logDate;
    }

    public void setLogDate(String logDate) {
        this.logDate = logDate;
    }

    public String getLogTime() {
        return logTime;
    }

    public void setLogTime(String logTime) {
        this.logTime = logTime;
    }

    public String getDoneBy() {
        return doneBy;
    }

    public void setDoneBy(String doneBy) {
        this.doneBy = doneBy;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
    
}
