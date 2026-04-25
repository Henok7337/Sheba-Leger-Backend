package com.shebaledger.core.dto.response;

import java.util.List;

public class SmsInboxResponse {
    private SmsMessageData SMSMessageData;

    public SmsInboxResponse() {
    }

    public SmsInboxResponse(SmsMessageData SMSMessageData) {
        this.SMSMessageData = SMSMessageData;
    }

    public SmsMessageData getSMSMessageData() {
        return SMSMessageData;
    }

    public void setSMSMessageData(SmsMessageData SMSMessageData) {
        this.SMSMessageData = SMSMessageData;
    }

    public static class SmsMessageData {
        private List<InboxMessage> Messages;

        public SmsMessageData() {
        }

        public SmsMessageData(List<InboxMessage> Messages) {
            this.Messages = Messages;
        }

        public List<InboxMessage> getMessages() {
            return Messages;
        }

        public void setMessages(List<InboxMessage> Messages) {
            this.Messages = Messages;
        }
    }

    public static class InboxMessage {
        private String linkId;
        private String text;
        private String to;
        private Integer id;
        private String date;
        private String from;

        public InboxMessage() {
        }

        public String getLinkId() {
            return linkId;
        }

        public void setLinkId(String linkId) {
            this.linkId = linkId;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public String getTo() {
            return to;
        }

        public void setTo(String to) {
            this.to = to;
        }

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public String getDate() {
            return date;
        }

        public void setDate(String date) {
            this.date = date;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }
    }
}
