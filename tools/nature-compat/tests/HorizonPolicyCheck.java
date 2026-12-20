package friends.nature;

public final class HorizonPolicyCheck {
    public static void main(String[] args) {
        HorizonPolicy p=new HorizonPolicy();
        long warm=60_000_000_000L;
        for(int i=0;i<30;i++)p.sample(i*2_000_000_000L,150,false);
        assert p.workers==1;
        for(int i=0;i<5;i++)p.sample(warm,100,false);
        assert p.workers==1;
        p.sample(warm,100,false);
        assert p.workers==2;
        p.sample(warm,45,false);
        assert p.workers==2;
        p.sample(warm,41,false);
        assert p.workers==1 && !p.throttle;
        for(int i=0;i<6;i++)p.sample(warm,58,false);
        assert p.workers==2;
        p.sample(warm,40,false);
        assert p.workers==1 && !p.throttle;
        p.sample(warm,40,false);
        assert p.throttle;
        for(int i=0;i<3;i++)p.sample(warm,60,false);
        assert !p.throttle;
        for(int i=0;i<6;i++)p.sample(warm,130,false);
        assert p.workers==2;
        for(int i=0;i<2;i++)p.sample(warm,130,true);
        assert p.throttle && p.workers==1;
        p.reset();
        assert p.workers==1 && !p.throttle;
        System.out.println("HorizonPolicy checks passed");
    }
}
