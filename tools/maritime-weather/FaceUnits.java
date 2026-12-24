package friends.maritime;

/** Conversion happens at the point of formatting, after gauge and trend calculations. */
public final class FaceUnits {
    private FaceUnits(){}
    public static double kmh(double metresPerSecond){return metresPerSecond*3.6;}
    public static String bar(String format,Object[] values){
        if(values.length>0&&values[0] instanceof Number n &&
                (format.contains("%.1f hPa")||format.equals("%.0f mb"))){
            format=format.replace("%.1f hPa","%.4f bar").replace("%.0f mb","%.4f bar");
            values=values.clone();
            values[0]=n.doubleValue()/1000;
        }
        return String.format(format,values);
    }
    public static Object[] velocity(Object[] values){
        if(values.length>0&&values[0] instanceof Number n){
            values=values.clone();
            values[0]=kmh(n.doubleValue());
        }
        return values;
    }
}
