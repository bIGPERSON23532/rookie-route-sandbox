package rookieroute.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import rookieroute.sim.Compiler;
import rookieroute.sim.StarterCode;

class TidyTest {
    @Test void ourOwnCodeStaysTheSame() {
        for (StarterCode.Start start : new StarterCode.Start[] {StarterCode.TANK, StarterCode.ARM, StarterCode.LAUNCHER}) start.files().forEach((name, code) -> assertEquals(code, Tidy.tidy(code), name));
        for (Compiler.Kind kind : Compiler.Kind.values()) { String code = StarterCode.emptyOpMode("Mine", "Mine", kind); assertEquals(code, Tidy.tidy(code)); }
    }

    @Test void messyCodeIsLinedUp() {
        String messy = """
            @TeleOp(name="A  =b")
              public class A extends LinearOpMode{
            @Override
                public void runOpMode(){
            int x=5;double y =gamepad1.left_stick_y*-1;
            // a,b=c
                    if(x==5&&y>=0.5){
            x+=1;
              }else if(x<3)
            x=-2;
            else{
            y=0;
            }
               for(int i=0;i<3;i++){sleep(5);}
            double sum=x
            +y;
            lift.setPower(
            Math.max(x,y),
            'a');

            switch(x){
            case 1:
            y=1;
            break;
            default:
            y=2;
            }
            int[] all={
            1,2,
            3
            };
            run(new Runnable(){
            public void run(){
            x++;
            }
            });
            /*
            * note
            */
            String s="if(x){  ";   // end,here
            }
            }
            """;
        String tidy = """
            @TeleOp(name = "A  =b")
            public class A extends LinearOpMode {
                @Override
                public void runOpMode() {
                    int x = 5; double y = gamepad1.left_stick_y*-1;
                    // a,b=c
                    if (x == 5 && y >= 0.5) {
                        x += 1;
                    } else if (x<3)
                        x = -2;
                    else {
                        y = 0;
                    }
                    for (int i = 0; i<3; i++) {sleep(5);}
                    double sum = x
                            +y;
                    lift.setPower(
                            Math.max(x, y),
                            'a');

                    switch (x) {
                        case 1:
                            y = 1;
                            break;
                        default:
                            y = 2;
                    }
                    int[] all = {
                        1, 2,
                        3
                    };
                    run(new Runnable() {
                        public void run() {
                            x++;
                        }
                    });
                    /*
                     * note
                     */
                    String s = "if(x){  ";   // end,here
                }
            }
            """;
        assertEquals(tidy, Tidy.tidy(messy));
        assertEquals(tidy, Tidy.tidy(tidy), "doing it twice changes nothing");
    }

    @Test void halfWrittenCodeDoesNoHarm() {
        for (String code : new String[] {"", "}", "}}}\nint x", "class A {\n    void a( {\n    }\n", "String s = \"open\n    x();", "/* never closed\n  x", "if (a)\n\n\n", "a = 'x\n)]}", "\t\tx();\r\n"}) {
            assertEquals(code.replaceAll("\\s", ""), Tidy.tidy(code).replaceAll("\\s", ""));
            assertEquals(code.split("\n", -1).length, Tidy.tidy(code).split("\n", -1).length);
        }
    }
}
