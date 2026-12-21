package friends.nature;

public final class HorizonPolicyCheck {
    public static void main(String[] args) {
        HorizonPolicy p=new HorizonPolicy();
        assert p.workers==2;
        for(int i=0;i<5;i++)p.sample(100,false);
        assert p.workers==2;
        p.sample(100,false);
        assert p.workers==4;
        p.sample(45,false);
        for(int i=0;i<3;i++)p.sample(100,false);
        assert p.workers==4;
        for(int i=0;i<30;i++)p.sample(100,true);
        assert p.workers==2 && !p.throttle;
        p.sample(41,true);
        assert p.workers==1 && !p.throttle;
        p.sample(40,false);
        assert p.throttle && p.workers==1;
        for(int i=0;i<3;i++)p.sample(60,false);
        assert !p.throttle && p.workers==2;
        for(int i=0;i<3;i++)p.sample(60,false);
        assert p.workers==4;
        p.reset();
        assert p.workers==2 && !p.throttle;
        System.out.println("HorizonPolicy checks passed");
    }
}
