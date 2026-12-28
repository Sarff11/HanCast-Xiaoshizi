package cn.hancast.episodes;

public final class WireCheck {
    public static void main(String[] args) throws Exception {
        Wire cmd=Wire.parse(System.in);
        if(cmd==null) {
            System.out.write("rejected".getBytes("UTF-8"));
            return;
        }
        if (!Wire.hash("示例 剧场").equals(cmd.series)) throw new AssertionError("title mismatch");
        if (cmd.target!=Integer.parseInt(args[0])) throw new AssertionError("incorrect episode");
        cmd.reply(System.out,7);
    }
}
