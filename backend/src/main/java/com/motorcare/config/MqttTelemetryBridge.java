package com.motorcare.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.*;

/** Optional Java MQTT-to-REST bridge. Disabled unless motorcare.mqtt.enabled=true. */
@Component
@ConditionalOnProperty(name="motorcare.mqtt.enabled",havingValue="true")
public class MqttTelemetryBridge {
 private final MqttClient client; private final ObjectMapper mapper; private final RestClient api;
 public MqttTelemetryBridge(@Value("${motorcare.mqtt.broker-url:tcp://localhost:1883}") String broker,@Value("${motorcare.mqtt.username:}") String username,@Value("${motorcare.mqtt.password:}") String password,@Value("${motorcare.mqtt.topic-prefix:motorcare/telemetry}") String prefix,@Value("${motorcare.mqtt.api-url:http://localhost:8080/api/telemetry}") String apiUrl,@Value("${motorcare.mqtt.api-token:}") String token,ObjectMapper mapper)throws Exception{
  if(token==null||token.isBlank())throw new IllegalStateException("MOTORCARE_API_TOKEN is required when MQTT_ENABLED=true");this.mapper=mapper;this.api=RestClient.builder().defaultHeader("Authorization","Bearer "+token).build();String clientId="motorcare-java-"+UUID.randomUUID();client=new MqttClient(broker,clientId);MqttConnectOptions options=new MqttConnectOptions();options.setAutomaticReconnect(true);options.setCleanSession(true);options.setConnectionTimeout(10);if(!username.isBlank())options.setUserName(username);if(!password.isBlank())options.setPassword(password.toCharArray());if(broker.startsWith("ssl://"))options.setSocketFactory(javax.net.ssl.SSLSocketFactory.getDefault());client.setCallback(new MqttCallback(){public void connectionLost(Throwable cause){}public void deliveryComplete(IMqttDeliveryToken token){}public void messageArrived(String topic,MqttMessage message){try{String prefixSlash=prefix+"/";if(!topic.startsWith(prefixSlash))return;long motorId=Long.parseLong(topic.substring(prefixSlash.length()));Map<String,Object> payload=mapper.readValue(message.getPayload(),Map.class);payload.put("motorId",motorId);api.post().uri(apiUrl).body(payload).retrieve().toBodilessEntity();}catch(Exception ignored){/* Invalid or unauthorized messages are intentionally not retried blindly. */}}});client.connect(options);client.subscribe(prefix+"/+",1);
 }
 @PreDestroy public void close(){try{if(client.isConnected())client.disconnect();client.close();}catch(Exception ignored){}}
}
