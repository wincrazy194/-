package com.hydro.iot.protocol;

/**
 * JT/T 808 协议消息体模型
 *
 * 帧结构:
 * [7E][消息体长度 2B][消息ID 2B][终端手机号 6B BCD][流水号 2B][消息体 N][校验码 1B][7E]
 */
public class JT808Message {

    /** 消息 ID */
    private int messageId;

    /** 消息体属性（含长度+分包信息） */
    private int messageBodyProps;

    /** 终端手机号（BCD 编码，转 String） */
    private String terminalPhone;

    /** 流水号 */
    private int flowId;

    /** 消息体原始字节 */
    private byte[] body;

    /** 校验码 */
    private int checksum;

    /** 是否通过校验 */
    private boolean checksumValid;

    /** 解析后的附加字段 */
    private String alarmFlag;
    private String statusFlag;
    private double longitude;   // 度 * 10^-6
    private double latitude;
    private short altitude;
    private short speed;        // 0.1 km/h
    private short direction;    // 0-359 度
    private String timestamp;   // yyMMddHHmmss

    public int getMessageId() { return messageId; }
    public void setMessageId(int messageId) { this.messageId = messageId; }
    public int getMessageBodyProps() { return messageBodyProps; }
    public void setMessageBodyProps(int messageBodyProps) { this.messageBodyProps = messageBodyProps; }
    public int getBodyLength() { return messageBodyProps & 0x03FF; }
    public String getTerminalPhone() { return terminalPhone; }
    public void setTerminalPhone(String terminalPhone) { this.terminalPhone = terminalPhone; }
    public int getFlowId() { return flowId; }
    public void setFlowId(int flowId) { this.flowId = flowId; }
    public byte[] getBody() { return body; }
    public void setBody(byte[] body) { this.body = body; }
    public int getChecksum() { return checksum; }
    public void setChecksum(int checksum) { this.checksum = checksum; }
    public boolean isChecksumValid() { return checksumValid; }
    public void setChecksumValid(boolean checksumValid) { this.checksumValid = checksumValid; }
    public String getAlarmFlag() { return alarmFlag; }
    public void setAlarmFlag(String alarmFlag) { this.alarmFlag = alarmFlag; }
    public String getStatusFlag() { return statusFlag; }
    public void setStatusFlag(String statusFlag) { this.statusFlag = statusFlag; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public short getAltitude() { return altitude; }
    public void setAltitude(short altitude) { this.altitude = altitude; }
    public short getSpeed() { return speed; }
    public void setSpeed(short speed) { this.speed = speed; }
    public short getDirection() { return direction; }
    public void setDirection(short direction) { this.direction = direction; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
