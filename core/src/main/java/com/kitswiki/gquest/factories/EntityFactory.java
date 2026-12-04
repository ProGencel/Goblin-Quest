package com.kitswiki.gquest.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntityListener;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.tiles.AnimatedTiledMapTile;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.FloatArray;
import com.kitswiki.gquest.ai.enemy.EnemyAI;
import com.kitswiki.gquest.ai.SteerableBody;
import com.kitswiki.gquest.ai.pathfinding.TileGraph;
import com.kitswiki.gquest.ai.skeleton.SkeletonAI;
import com.kitswiki.gquest.components.*;
import com.kitswiki.gquest.managers.AudioManager;
import com.kitswiki.gquest.map.TiledMapReader;

import static com.kitswiki.gquest.utils.Constants.PLAYER_FIX_BIT;
import static com.kitswiki.gquest.utils.Constants.UNIT_SCALE;

public class EntityFactory {

    private final World world;
    private final TiledMapReader mapReader;
    private final Engine engine;
    private TileGraph graph;

    private final FloatArray patrolCords = new FloatArray();
    private final AudioManager audioManager;

    public EntityFactory(World world, TiledMapReader mapReader, Engine engine, AudioManager audioManager) {
        this.world = world;
        this.mapReader = mapReader;
        this.engine = engine;
        this.audioManager = audioManager;

        setPatrolCords();
    }

    public Entity createPlayer(Vector2 pos, InventoryComponent i, HealthComponent h)
    {
        Entity e = new Entity();

        TransformComponent t = new TransformComponent();
        t.position.set(pos);

        BodyComponent b = new BodyComponent();
        FixtureDef fdef = new FixtureDef();
        fdef.filter.categoryBits = PLAYER_FIX_BIT;
        b.body = handleBodyForDynamicCircle(pos,1,true,fdef);
        b.body.setUserData(e);

        AnimationComponent a = new AnimationComponent();
        a.layers.add("base");
        a.layers.add("mophair");
        a.layers.add("tools");

        TextureComponent tex = new TextureComponent();
        int PLAYER_FEET_PADDING = 25;
        int PLAYER_FRAME_HEIGHT = 64;
        tex.offsetY = (-PLAYER_FRAME_HEIGHT / 2f + PLAYER_FEET_PADDING) * UNIT_SCALE;

        SteerableComponent s = engine.createComponent(SteerableComponent.class);
        s.steerableBody = new SteerableBody(b.body,0.5f);

        e.add(t);
        e.add(b);
        e.add(new StateComponent());
        e.add(a);
        e.add(tex);
        e.add(new PlayerComponent());
        e.add(new MovementComponent());
        e.add(new ContactComponent());
        e.add(s);
        e.add(h);
        e.add(new DeadComponent());
        e.add(i);

        return e;
    }

    public Entity createSkeleton(TiledMapReader.MapTileObject mapObject,String type)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.x = mapObject.x + mapObject.width / 2f;
        t.position.y = mapObject.y + mapObject.height / 2f;

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,1,false);
        b.body.setUserData(e);
        b.body.setType(BodyDef.BodyType.StaticBody);

        AnimationComponent a = new AnimationComponent();
        if("boss".equals(type))
        {
            a.layers.add("boss");
        }
        else
        {
            a.layers.add("skeleton");
        }
        a.frameDuration = 0.14f;

        TextureComponent tex = new TextureComponent();
        tex.offsetY = spriteOffsetY(mapObject);
        tex.flipped = mapObject.getBool("isFlipped",true);

        DialogComponent d = new DialogComponent();
        d.dialogId = mapObject.allProperties.get("identity", String.class);

        SkeletonAIComponent ai = new SkeletonAIComponent();
        SteerableBody steerable = new SteerableBody(b.body,0.5f);
        steerable.setMaxLinearAcceleration(12f);
        steerable.setMaxLinearSpeed(2.5f);

        Vector2 dest = mapReader.getPoint("skeleton_target","skeleton_target").getPosition(); //bu path navigatorda sey oluyor
        Vector2 startPos = t.position.cpy(); //!!!!!!!!!!!!

        ai.locs.put("cave",dest);
        ai.locs.put("start",startPos);
        ai.homeFlipped = tex.flipped;
        ai.skeletonAI = new SkeletonAI(steerable,ai.locs,graph,15f);

        e.add(t);
        e.add(new StateComponent());
        e.add(b);
        e.add(a);
        e.add(tex);
        e.add(d);
        e.add(ai);
        e.add(new StateComponent());
        e.add(new InteractComponent());

        return e;
    }

    public Entity createBadGoblin(TiledMapReader.MapTileObject mapObject, Entity player)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.x = mapObject.x + mapObject.width / 2f;
        t.position.y = mapObject.y + mapObject.height / 2f;

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,1,true);

        AnimationComponent a = new AnimationComponent();
        a.layers.add("badGoblin");

        TextureComponent tex = new TextureComponent();
        tex.offsetY = spriteOffsetY(mapObject);

        EnemyAIComponent ai = engine.createComponent(EnemyAIComponent.class);
        SteerableBody steerable = new SteerableBody(b.body, 0.5f);
        steerable.setMaxLinearSpeed(2.5f);
        steerable.setMaxLinearAcceleration(10f);

        ai.enemyAI = new EnemyAI(steerable, player.getComponent(SteerableComponent.class).steerableBody,world,graph);
        for(int i = 0;i<10;i++)
        {
            int randIndex = MathUtils.random(0,patrolCords.size-2);
            while(randIndex % 2 == 0)
            {
                randIndex = MathUtils.random(0,patrolCords.size-2);
            }
            addPatrolTile(ai.enemyAI, (int) patrolCords.get(randIndex),(int) patrolCords.get(randIndex-1),graph.height);
        }

        e.add(t);
        e.add(b);
        e.add(a);
        e.add(tex);
        e.add(ai);
        e.add(new StateComponent());
        e.add(new CanDamageComponent());

        return e;
    }

    public Entity createGoblin(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = new Entity();


        TransformComponent t = new TransformComponent();
        t.position.x = mapObject.x + mapObject.width/2;
        t.position.y = mapObject.y + mapObject.height/2;

        AnimationComponent a = new AnimationComponent();
        a.layers.add("spr");
        setRandomHair(mapObject,a);

        TextureComponent tex = new TextureComponent();
        tex.offsetY = spriteOffsetY(mapObject);
        tex.flipped = mapObject.getBool("isFlipped",true);

        DialogComponent d = new DialogComponent();
        d.dialogId = mapObject.allProperties.get("identity", String.class);

        BodyComponent b = new BodyComponent();
        b.body = handleBodyForStaticRect(mapObject);
        b.body.setUserData(e); //INTERACT ICIN ONEMLI !!!!


        e.add(t);
        e.add(new StateComponent());
        e.add(a);
        e.add(tex);
        e.add(d);
        e.add(b);
        e.add(new InteractComponent());
        if(d.dialogId.equals("goblin"))
        {
            e.add(new ExcComponent());
        }

        return e;
    }

    public Entity createStaticObjects(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = new Entity();

        TransformComponent t = new TransformComponent();
        t.position.x = mapObject.x + mapObject.width/2;
        t.position.y = mapObject.y + mapObject.height/2;

        TextureComponent tex = new TextureComponent();
        tex.regions.add(mapObject.region);
        tex.offsetY = spriteOffsetY(mapObject);
        tex.flipped = mapObject.getBool("isFlipped",false);
        e.add(t);
        e.add(tex);

        addAnimIfAnim(mapObject, e);

        return e;
    }

    public Entity createCollectableObjects(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.x = mapObject.x + mapObject.width/2;
        t.position.y = mapObject.y + mapObject.height/2;

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.regions.add(mapObject.region);
        tex.offsetY = spriteOffsetY(mapObject);
        tex.flipped = mapObject.getBool("isFlipped",false);

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForStaticRect(mapObject);
        b.body.setUserData(e);

        CollectableComponent c = engine.createComponent(CollectableComponent.class);
        c.id = mapObject.getString("cid","");

        addAnimIfAnim(mapObject, e);

        engine.addEntityListener(new EntityListener() {
            @Override
            public void entityAdded(Entity en) {}

            @Override
            public void entityRemoved(Entity en) {
                if (en == e) {
                    audioManager.playSound(AudioManager.TYPE.DUCK, AudioManager.OPT.ONCE,1);
                }
            }
        });

        e.add(t);
        e.add(tex);
        e.add(c);
        e.add(b);

        engine.addEntity(e);

        return e;
    }

    private void setRandomHair(TiledMapReader.MapTileObject mapObject, AnimationComponent a)
    {
        String[] hairs = {"bowlhair","curlyhair","longhair","mophair","shorthair","spikeyhair","nohair"};

        int id  = mapObject.allProperties.get("id", Integer.class);
        id %= 6;
        if(!(id == 5))
        {
            a.layers.add(hairs[id]);
        }
    }

    private float spriteOffsetY(TiledMapReader.MapTileObject m) {
        int frameH = m.getInt("FRAME_H", 16);
        return (-frameH / 2f + m.getFloat("OFFSET_Y", 0f)) * UNIT_SCALE;
    }

    private void addAnimIfAnim(TiledMapReader.MapTileObject mapObject, Entity e) {
        if(mapObject.getBool("isAnim",false))
        {
            AnimationComponent a = new AnimationComponent();
            AnimatedTiledMapTile animTile = (AnimatedTiledMapTile) mapObject.tile;
            Array<TextureRegion> frames = new Array<>();
            for(StaticTiledMapTile ft : animTile.getFrameTiles())
            {
                frames.add(ft.getTextureRegion());
            }
            float frameDuration = animTile.getAnimationIntervals()[0] / 1000f;
            a.tileAnim = new Animation<>(frameDuration,frames, Animation.PlayMode.LOOP);
            e.add(a);
            e.add(new StateComponent());
        }
    }

    private Body handleBodyForStaticRect(TiledMapReader.MapTileObject mapTileObject)
    {
        Array<TiledMapReader.MapShape> shapes = mapTileObject.shapes;

        float halfW = mapTileObject.width / 2f;
        float halfH = mapTileObject.height / 2f;

        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.StaticBody;
        bodyDef.position.set(mapTileObject.x + halfW, mapTileObject.y + halfH);
        bodyDef.fixedRotation = true;

        Body b = world.createBody(bodyDef);

        for(TiledMapReader.MapShape m : shapes)
        {
            Rectangle r = m.bounds;
            float bodyX = mapTileObject.x + halfW;
            float bodyY = mapTileObject.y + halfH;

            PolygonShape shape = new PolygonShape();
            Vector2 center = new Vector2(
                r.x + r.width / 2f - bodyX,
                r.y + r.height / 2f - bodyY);
            shape.setAsBox(r.width / 2f, r.height / 2f,center,0f);
            b.createFixture(shape, 1f);
            shape.dispose();
        }

        return b;
    }

    private Body handleBodyForDynamicCircle(Vector2 pos, float radius, boolean isSensor)
    {
        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.DynamicBody;
        bodyDef.position.set(pos);
        bodyDef.fixedRotation = true;

        Body b = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.1f);
        shape.setPosition(new Vector2(0,-0.3f));
        b.createFixture(shape,1);
        shape.dispose();

        if(isSensor)
        {
            CircleShape sensorShape = new CircleShape();
            sensorShape.setRadius(radius);
            FixtureDef fdef = new FixtureDef();
            fdef.isSensor = true;
            fdef.shape = sensorShape;
            b.createFixture(fdef);
            sensorShape.dispose();
        }


        return b;
    }

    private Body handleBodyForDynamicCircle(Vector2 pos, float radius, boolean isSensor, FixtureDef def)
    {
        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.DynamicBody;
        bodyDef.position.set(pos);
        bodyDef.fixedRotation = true;

        Body b = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.1f);
        shape.setPosition(new Vector2(0,-0.3f));

        def.shape = shape;
        b.createFixture(def);
        shape.dispose();

        if(isSensor)
        {
            CircleShape sensorShape = new CircleShape();
            sensorShape.setRadius(radius);
            FixtureDef fdef = new FixtureDef();
            fdef.isSensor = true;
            fdef.shape = sensorShape;
            fdef.filter.categoryBits = PLAYER_FIX_BIT;
            b.createFixture(fdef);
            sensorShape.dispose();
        }


        return b;
    }


    public void addPatrolTile(EnemyAI ai,int tx, int tyFromTop, int mapH) {
        int ty = mapH - 1 - tyFromTop;
        ai.nav.patrolPoints.add(new Vector2(
            (tx + 0.5f) * graph.tileSize,
            (ty + 0.5f) * graph.tileSize));
    }

    private void setPatrolCords()
    {
        for(int x = 31 ; x<=74 ; x++)
        {
            for(int y = 68 ; y >= 26 ; y--)
            {
                patrolCords.add(x,y);
            }
        }
        for(int x = 93 ; x>=5 ; x--)
        {
            for(int y = 90 ; y <= 93 ; y++)
            {
                patrolCords.add(x,y);
            }
        }
        for(int x = 56 ; x>=48 ; x--)
        {
            for(int y = 91 ; y >= 77 ; y--)
            {
                patrolCords.add(x,y);
            }
        }
        for(int x = 10 ; x<=20 ; x++)
        {
            for(int y = 10 ; y <= 20 ; y++)
            {
                patrolCords.add(x,y);
            }
        }
        for(int x = 89 ; x>=79 ; x--)
        {
            for(int y = 20 ; y >= 10 ; y--)
            {
                patrolCords.add(x,y);
            }
        }
        for(int x = 88 ; x<=92 ; x++)
        {
            for(int y = 19 ; y <= 25 ; y++)
            {
                patrolCords.add(x,y);
            }
        }

    }

    public void setGraph(TileGraph graph)
    {
        this.graph = graph;
    }

}
