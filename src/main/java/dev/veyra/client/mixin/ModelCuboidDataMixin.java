package dev.veyra.client.mixin;

import dev.veyra.client.Veyra;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelCuboidData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import java.util.Set;

/**
 * Adds configurable depth to the six vanilla outer player-skin cuboids.
 * UV coordinates identify the vanilla 64x64 skin overlay parts.
 */
@Mixin(ModelCuboidData.class)
public abstract class ModelCuboidDataMixin {
    @ModifyArgs(
        method="createCuboid",
        at=@At(
            value="INVOKE",
            target="Lnet/minecraft/client/model/ModelPart$Cuboid;<init>(IIFFFFFFFFFZFFLjava/util/Set;)V"
        )
    )
    private void veyra$addSkinLayerDepth(Args args) {
        if (!Veyra.enabled[38]) return;
        int u=args.get(0);
        int v=args.get(1);
        int textureWidth=args.get(12);
        int textureHeight=args.get(13);
        if(textureWidth!=64||textureHeight!=64)return;

        float sizeX=args.get(5),sizeY=args.get(6),sizeZ=args.get(7);
        boolean head=u==32&&v==0&&sizeX==8f&&sizeY==8f&&sizeZ==8f&&Veyra.skinLayerHead;
        boolean jacket=u==16&&v==32&&sizeX==8f&&sizeY==12f&&sizeZ==4f&&Veyra.skinLayerJacket;
        boolean leftSleeve=u==48&&v==48&&(sizeX==3f||sizeX==4f)&&sizeY==12f&&sizeZ==4f&&Veyra.skinLayerLeftSleeve;
        boolean rightSleeve=u==40&&v==32&&(sizeX==3f||sizeX==4f)&&sizeY==12f&&sizeZ==4f&&Veyra.skinLayerRightSleeve;
        boolean leftPants=u==0&&v==48&&sizeX==4f&&sizeY==12f&&sizeZ==4f&&Veyra.skinLayerLeftPants;
        boolean rightPants=u==0&&v==32&&sizeX==4f&&sizeY==12f&&sizeZ==4f&&Veyra.skinLayerRightPants;
        boolean selected=head||jacket||leftSleeve||rightSleeve||leftPants||rightPants;
        if(!selected)return;

        float depth=Veyra.skinLayerDepth;
        args.set(8,((Float)args.get(8))+depth);
        args.set(9,((Float)args.get(9))+depth);
        args.set(10,((Float)args.get(10))+depth);
    }
}