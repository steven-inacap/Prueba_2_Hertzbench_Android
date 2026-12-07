#include <WiFi.h>
#include <WebServer.h>
#include <mbedtls/md.h>
#include <cstring>
#include "secrets.h"

WebServer server(80);
const int SENSOR_PIN=34, RELAY_PIN=26, LED_PIN=2;
int thresholdC=30;
bool manualMode=false, manualOn=false;
uint64_t lastCounter=0;

float readTemperatureC() {
  // Simulación analógica 0..4095 -> 0..50 °C. Adaptar al sensor físico.
  return (analogRead(SENSOR_PIN)/4095.0f)*50.0f;
}
String toHex(const uint8_t* b,size_t n) {
  const char* h="0123456789abcdef"; String s;
  for(size_t i=0;i<n;i++){ s+=h[(b[i]>>4)&15]; s+=h[b[i]&15]; }
  return s;
}
String signMessage(const String& msg) {
  uint8_t digest[32]; const mbedtls_md_info_t* info=mbedtls_md_info_from_type(MBEDTLS_MD_SHA256);
  mbedtls_md_hmac(info,(const unsigned char*)HMAC_SECRET,strlen(HMAC_SECRET),(const unsigned char*)msg.c_str(),msg.length(),digest);
  return toHex(digest,32);
}
String checksum(const String& s) {
  uint8_t x=0; for(size_t i=0;i<s.length();i++) x^=(uint8_t)s[i];
  char b[3]; snprintf(b,sizeof(b),"%02X",x); return String(b);
}
void updateOutput(float t) {
  bool on=manualMode?manualOn:(t>=thresholdC);
  digitalWrite(RELAY_PIN,on?HIGH:LOW); digitalWrite(LED_PIN,on?HIGH:LOW);
}
void reading() {
  float t=readTemperatureC(); updateOutput(t);
  bool on=digitalRead(RELAY_PIN)==HIGH;
  String prefix="LEC;"+String(t,1)+";"+String(thresholdC)+";"+(on?"ON":"OFF");
  server.send(200,"text/plain",prefix+";"+checksum(prefix));
}
void command() {
  if(!server.hasArg("accion")||!server.hasArg("n")||!server.hasArg("sig")) { server.send(422,"text/plain","MISSING_ARGUMENT"); return; }
  String a=server.arg("accion"), sig=server.arg("sig");
  uint64_t n=strtoull(server.arg("n").c_str(),nullptr,10);
  String msg="CMD;"+a+";"+String((unsigned long long)n);
  if(signMessage(msg)!=sig) { server.send(401,"text/plain","INVALID_SIGNATURE"); return; }
  if(n<=lastCounter) { server.send(409,"text/plain","REPLAY_REJECTED"); return; }
  if(a.startsWith("UMBRAL:")) {
    int v=a.substring(7).toInt(); if(v<10||v>60) { server.send(422,"text/plain","THRESHOLD_OUT_OF_RANGE"); return; }
    thresholdC=v; manualMode=false;
  } else if(a=="ACT:ON") { manualMode=true; manualOn=true; }
  else if(a=="ACT:OFF") { manualMode=true; manualOn=false; }
  else if(a=="ACT:AUTO") { manualMode=false; }
  else { server.send(422,"text/plain","UNKNOWN_ACTION"); return; }
  lastCounter=n; updateOutput(readTemperatureC());
  server.send(200,"text/plain","ACK;"+String((unsigned long long)lastCounter));
}
void setup() {
  Serial.begin(115200); pinMode(RELAY_PIN,OUTPUT); pinMode(LED_PIN,OUTPUT); analogReadResolution(12);
  WiFi.mode(WIFI_STA); WiFi.begin(WIFI_SSID,WIFI_PASSWORD);
  while(WiFi.status()!=WL_CONNECTED){ delay(500); Serial.print("."); }
  Serial.println(); Serial.print("IP ESP32: "); Serial.println(WiFi.localIP());
  server.on("/lectura",HTTP_GET,reading); server.on("/cmd",HTTP_GET,command);
  server.begin(); Serial.println("HTTP listo");
}
void loop(){ server.handleClient(); delay(2); }
