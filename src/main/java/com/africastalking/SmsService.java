package com.africastalking;

import com.africastalking.sms.Recipient;
import java.io.IOException;
import java.util.List;

public interface SmsService {
    List<Recipient> send(String message, String from, String[] to, boolean flash) throws IOException;
    List<Recipient> send(String message, String[] to, boolean flash) throws IOException;
}
