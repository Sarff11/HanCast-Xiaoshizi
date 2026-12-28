package cn.hancast.episodes;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;

// 仅接受配套控制器的 GetMediaInfo 与 Seek(TRACK_NR) 两种固定格式。
final class Wire {
    static final int PORT = 49236;
    static final String SERVICE = "urn:schemas-upnp-org:service:AVTransport:1";
    static final String BEGIN = "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><s:Body>";
    static final String END = "</s:Body></s:Envelope>";
    static final String TRACK = "<Unit>TRACK_NR</Unit><Target>";
    static final String INSTANCE = "<InstanceID>0</InstanceID>";
    final String series;
    final int target;

    Wire(String series, int target) { this.series=series; this.target=target; }

    static String hash(String s) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : bytes) b.append(String.format(Locale.ROOT,"%02x",x & 255));
            return b.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static boolean local(String s) {
        if (s == null || !s.matches("([0-9]{1,3}\\.){3}[0-9]{1,3}")) return false;
        String[] p = s.split("\\.");
        for (String n : p)
            if (Integer.parseInt(n)>255 || (n.length()>1 && n.startsWith("0"))) return false;
        int a=Integer.parseInt(p[0]), b=Integer.parseInt(p[1]);
        return (a==10 || (a==192 && b==168) || (a==172 && b>=16 && b<=31));
    }

    static String action(String name, String body) {
        return BEGIN + "<u:" + name + " xmlns:u=\"" + SERVICE + "\">" + body + "</u:" + name + ">" + END;
    }

    static Wire parse(InputStream in) throws IOException {
        StringBuilder h = new StringBuilder();
        while (h.length()<4096) {
            int c = in.read();
            if (c<0 || c>127) return null;
            h.append((char)c);
            int n = h.length();
            if (n>=4 && h.substring(n-4).equals("\r\n\r\n")) break;
        }
        String[] lines=h.toString().split("\r\n");
        if (lines.length<4 || !lines[0].equals("POST /avtransport HTTP/1.1") || h.length()>=4096) return null;
        Map<String,String> headers=new HashMap<>();
        for (int i=1;i<lines.length;i++) {
            int sep=lines[i].indexOf(':');
            if(sep<1 || headers.put(lines[i].substring(0,sep).toLowerCase(Locale.ROOT),
                    lines[i].substring(sep+1).trim())!=null) return null;
        }
        String series=headers.get("x-hancast-series");
        String len=headers.get("content-length");
        if(series==null || !series.matches("[0-9a-f]{64}") || len==null ||
                !len.matches("[0-9]{1,4}") || headers.containsKey("transfer-encoding")) return null;
        int length=Integer.parseInt(len);
        if (length<1 || length>2048) return null;
        byte[] data=new byte[length];
        new DataInputStream(in).readFully(data);
        String body=new String(data,StandardCharsets.US_ASCII);
        String header=headers.get("soapaction");
        if (("\""+SERVICE+"#GetMediaInfo\"").equals(header) &&
                body.equals(action("GetMediaInfo",INSTANCE))) return new Wire(series,0);
        Matcher m=Pattern.compile("<Target>([1-9][0-9]{0,2}|1000)</Target>").matcher(body);
        if (!("\""+SERVICE+"#Seek\"").equals(header) || !m.find()) return null;
        int n=Integer.parseInt(m.group(1));
        return body.equals(action("Seek",INSTANCE+TRACK+n+"</Target>"))?new Wire(series,n):null;
    }

    void reply(OutputStream out, int total) throws IOException {
        String body;
        if (total<1) body=BEGIN+"<s:Fault><faultcode>s:Client</faultcode><faultstring>Not available</faultstring></s:Fault>"+END;
        else if (target>0) body=action("SeekResponse","");
        else body=action("GetMediaInfoResponse","<NrTracks>"+total+"</NrTracks><MediaDuration>00:00:00</MediaDuration>"
                +"<CurrentURI/><CurrentURIMetaData/><NextURI/><NextURIMetaData/><PlayMedium>NETWORK</PlayMedium>"
                +"<RecordMedium>NOT_IMPLEMENTED</RecordMedium><WriteStatus>NOT_IMPLEMENTED</WriteStatus>");
        String msg="HTTP/1.1 "+(total>0?"200 OK":"500 Internal Server Error")+
                "\r\nContent-Type: text/xml; charset=utf-8\r\nConnection: close\r\nContent-Length: "+body.length()+"\r\n\r\n"+body;
        out.write(msg.getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }
}
