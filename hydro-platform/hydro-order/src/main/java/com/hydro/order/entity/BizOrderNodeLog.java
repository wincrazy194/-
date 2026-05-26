package com.hydro.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("biz_order_node_log")
public class BizOrderNodeLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String nodeType;
    private Long executorUserId;
    private String locationLngLat;
    private String snapshotImgs;
    private String signatureUrl;
    private String hashProof;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }
    public Long getExecutorUserId() { return executorUserId; }
    public void setExecutorUserId(Long executorUserId) { this.executorUserId = executorUserId; }
    public String getLocationLngLat() { return locationLngLat; }
    public void setLocationLngLat(String locationLngLat) { this.locationLngLat = locationLngLat; }
    public String getSnapshotImgs() { return snapshotImgs; }
    public void setSnapshotImgs(String snapshotImgs) { this.snapshotImgs = snapshotImgs; }
    public String getSignatureUrl() { return signatureUrl; }
    public void setSignatureUrl(String signatureUrl) { this.signatureUrl = signatureUrl; }
    public String getHashProof() { return hashProof; }
    public void setHashProof(String hashProof) { this.hashProof = hashProof; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
