package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rebuilds the vanilla outer-skin cuboids as pixel-sized raised surface geometry.
 * Each visible skin texel keeps its own UV cell, rather than inflating one flat box.
 */
@Mixin(ModelPart.Cuboid.class)
public abstract class SkinLayerVoxelMixin {
    @Shadow @Final @Mutable private ModelPart.Quad[] sides;

    @Unique
    private record Face(float ox,float oy,float oz,
                        float ux,float uy,float uz,
                        float vx,float vy,float vz,
                        float nx,float ny,float nz,
                        int texU,int texV,int width,int height) {}

    @Inject(method="<init>", at=@At("TAIL"))
    private void veyra$buildRaisedSkinPixels(int u,int v,
            float x,float y,float z,float sizeX,float sizeY,float sizeZ,
            float extraX,float extraY,float extraZ,boolean mirror,
            float textureWidth,float textureHeight,java.util.Set<net.minecraft.util.math.Direction> visibleSides,
            CallbackInfo ci) {
        if(!Veyra.enabled[38]||textureWidth!=64f||textureHeight!=64f)return;
        int w=Math.round(sizeX),h=Math.round(sizeY),d=Math.round(sizeZ);
        boolean head=u==32&&v==0&&w==8&&h==8&&d==8&&Veyra.skinLayerHead;
        boolean jacket=u==16&&v==32&&w==8&&h==12&&d==4&&Veyra.skinLayerJacket;
        boolean leftSleeve=u==48&&v==48&&(w==3||w==4)&&h==12&&d==4&&Veyra.skinLayerLeftSleeve;
        boolean rightSleeve=u==40&&v==32&&(w==3||w==4)&&h==12&&d==4&&Veyra.skinLayerRightSleeve;
        boolean leftPants=u==0&&v==48&&w==4&&h==12&&d==4&&Veyra.skinLayerLeftPants;
        boolean rightPants=u==0&&v==32&&w==4&&h==12&&d==4&&Veyra.skinLayerRightPants;
        if(!(head||jacket||leftSleeve||rightSleeve||leftPants||rightPants))return;

        float depth=Math.max(0.05f,Math.min(1f,Veyra.skinLayerDepth*1.8f));
        float minX=x-extraX,minY=y-extraY,minZ=z-extraZ;
        float maxX=x+sizeX+extraX,maxY=y+sizeY+extraY,maxZ=z+sizeZ+extraZ;
        List<ModelPart.Quad> mesh=new ArrayList<>(640);

        // Face UV layout follows the standard 64x64 Minecraft skin cube net.
        addFace(mesh,new Face(minX,minY,minZ, 1,0,0, 0,1,0, 0,0,-1, u+d,v+d,w,h),depth,textureWidth,textureHeight);
        addFace(mesh,new Face(maxX,minY,maxZ, -1,0,0, 0,1,0, 0,0,1, u+d+w+d,v+d,w,h),depth,textureWidth,textureHeight);
        addFace(mesh,new Face(minX,minY,maxZ, 1,0,0, 0,0,-1, 0,-1,0, u+d+w,v,w,d),depth,textureWidth,textureHeight);
        addFace(mesh,new Face(minX,maxY,maxZ, 1,0,0, 0,0,-1, 0,1,0, u+d,v,w,d),depth,textureWidth,textureHeight);
        addFace(mesh,new Face(minX,minY,maxZ, 0,0,-1, 0,1,0, -1,0,0, u,v+d,d,h),depth,textureWidth,textureHeight);
        addFace(mesh,new Face(maxX,minY,minZ, 0,0,1, 0,1,0, 1,0,0, u+d+w,v+d,d,h),depth,textureWidth,textureHeight);

        if(!mesh.isEmpty())this.sides=mesh.toArray(ModelPart.Quad[]::new);
    }

    @Unique
    private static void addFace(List<ModelPart.Quad> out,Face f,float depth,float tw,float th) {
        if(!Veyra.skinLayerQuality){addFacePerformance(out,f,depth,tw,th);return;}
        for(int py=0;py<f.height;py++)for(int px=0;px<f.width;px++){
            float bx=f.ox+f.ux*px+f.vx*py;
            float by=f.oy+f.uy*px+f.vy*py;
            float bz=f.oz+f.uz*px+f.vz*py;
            float x0=bx+f.nx*depth,y0=by+f.ny*depth,z0=bz+f.nz*depth;
            float x1=x0+f.ux,y1=y0+f.uy,z1=z0+f.uz;
            float x2=x1+f.vx,y2=y1+f.vy,z2=z1+f.vz;
            float x3=x0+f.vx,y3=y0+f.vy,z3=z0+f.vz;
            int tu=f.texU+px,tv=f.texV+py;
            float u0=tu/tw,v0=tv/th,u1=(tu+1)/tw,v1=(tv+1)/th;
            out.add(quad(x0,y0,z0,x1,y1,z1,x2,y2,z2,x3,y3,z3,u0,v0,u1,v1,f.nx,f.ny,f.nz));

            // Extrude every texel as its own tiny voxel. The wall UVs sample
            // the same texel, preserving its color and transparency.
            addWall(out,bx,by,bz,bx+f.ux,by+f.uy,bz+f.uz,
                    f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.ux,f.uy,f.uz,-f.nx,-f.ny,-f.nz));
            addWall(out,bx+f.vx,by+f.vy,bz+f.vz,
                    bx+f.ux+f.vx,by+f.uy+f.vy,bz+f.uz+f.vz,
                    f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.ux,f.uy,f.uz,f.nx,f.ny,f.nz));
            addWall(out,bx,by,bz,bx+f.vx,by+f.vy,bz+f.vz,
                    f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(-f.nx,-f.ny,-f.nz,f.vx,f.vy,f.vz));
            addWall(out,bx+f.ux,by+f.uy,bz+f.uz,
                    bx+f.ux+f.vx,by+f.uy+f.vy,bz+f.uz+f.vz,
                    f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.nx,f.ny,f.nz,f.vx,f.vy,f.vz));
        }
    }

    @Unique
    private static void addFacePerformance(List<ModelPart.Quad> out,Face f,float depth,float tw,float th) {
        float x0=f.ox+f.nx*depth,y0=f.oy+f.ny*depth,z0=f.oz+f.nz*depth;
        float x1=x0+f.ux*f.width,y1=y0+f.uy*f.width,z1=z0+f.uz*f.width;
        float x2=x1+f.vx*f.height,y2=y1+f.vy*f.height,z2=z1+f.vz*f.height;
        float x3=x0+f.vx*f.height,y3=y0+f.vy*f.height,z3=z0+f.vz*f.height;
        float u0=f.texU/tw,v0=f.texV/th,u1=(f.texU+f.width)/tw,v1=(f.texV+f.height)/th;
        out.add(quad(x0,y0,z0,x1,y1,z1,x2,y2,z2,x3,y3,z3,u0,v0,u1,v1,f.nx,f.ny,f.nz));
        addWall(out,f.ox,f.oy,f.oz,f.ox+f.ux*f.width,f.oy+f.uy*f.width,f.oz+f.uz*f.width,
                f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.ux,f.uy,f.uz,-f.nx,-f.ny,-f.nz));
        float bx=f.ox+f.vx*f.height,by=f.oy+f.vy*f.height,bz=f.oz+f.vz*f.height;
        addWall(out,bx,by,bz,bx+f.ux*f.width,by+f.uy*f.width,bz+f.uz*f.width,
                f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.ux,f.uy,f.uz,f.nx,f.ny,f.nz));
        addWall(out,f.ox,f.oy,f.oz,f.ox+f.vx*f.height,f.oy+f.vy*f.height,f.oz+f.vz*f.height,
                f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(-f.nx,-f.ny,-f.nz,f.vx,f.vy,f.vz));
        float cx=f.ox+f.ux*f.width,cy=f.oy+f.uy*f.width,cz=f.oz+f.uz*f.width;
        addWall(out,cx,cy,cz,cx+f.vx*f.height,cy+f.vy*f.height,cz+f.vz*f.height,
                f.nx,f.ny,f.nz,depth,u0,v0,u1,v1,cross(f.nx,f.ny,f.nz,f.vx,f.vy,f.vz));
    }

    @Unique
    private static void addWall(List<ModelPart.Quad> out,
            float ax,float ay,float az,float bx,float by,float bz,
            float nx,float ny,float nz,float depth,
            float u0,float v0,float u1,float v1,Vector3f normal) {
        // The face quads are offset along +normal, so side walls must
        // bridge from the original cuboid edge to that raised edge.
        float cax=ax+nx*depth,cay=ay+ny*depth,caz=az+nz*depth;
        float cbx=bx+nx*depth,cby=by+ny*depth,cbz=bz+nz*depth;
        out.add(quad(ax,ay,az,bx,by,bz,cbx,cby,cbz,cax,cay,caz,
                u0,v0,u1,v1,normal.x,normal.y,normal.z));
    }

    @Unique
    private static ModelPart.Quad quad(
            float ax,float ay,float az,float bx,float by,float bz,
            float cx,float cy,float cz,float dx,float dy,float dz,
            float u0,float v0,float u1,float v1,float nx,float ny,float nz) {
        ModelPart.Vertex[] vertices={
            new ModelPart.Vertex(ax,ay,az,u0,v0),
            new ModelPart.Vertex(bx,by,bz,u1,v0),
            new ModelPart.Vertex(cx,cy,cz,u1,v1),
            new ModelPart.Vertex(dx,dy,dz,u0,v1)
        };
        Vector3fc direction=new Vector3f(nx,ny,nz);
        return new ModelPart.Quad(vertices,direction);
    }

    @Unique
    private static Vector3f cross(float ax,float ay,float az,float bx,float by,float bz) {
        return new Vector3f(ay*bz-az*by,az*bx-ax*bz,ax*by-ay*bx).normalize();
    }
}
