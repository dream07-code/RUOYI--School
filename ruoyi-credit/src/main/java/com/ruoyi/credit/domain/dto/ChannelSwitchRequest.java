package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ChannelSwitchRequest {

    @NotBlank(message = "通道状态不能为空")
    @Pattern(regexp = "OPEN|CLOSED", message = "通道状态只能为 OPEN 或 CLOSED")
    private String channelStatus;

    /** 变更原因，仅用于后台留痕 */
    private String reason;

    public String getChannelStatus() {
        return channelStatus;
    }

    public void setChannelStatus(String channelStatus) {
        this.channelStatus = channelStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
