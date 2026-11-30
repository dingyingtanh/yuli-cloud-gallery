package com.ding.yulipicturewisdombackend.manager.websocket.disruptor;

import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditRequestMessage;
import com.ding.yulipicturewisdombackend.model.entity.User;
import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

/**
 * 图片编辑事件
 */
@Data
public class PictureEditEvent {

    /**
     * 消息
     */
    private PictureEditRequestMessage pictureEditRequestMessage;

    /**
     * 当前用户的session
     */
    public WebSocketSession session;

    /**
     * 当前用户
     */
    public User user;

    /**
     * 图片 id
     */
    public Long pictureId;
    
}
