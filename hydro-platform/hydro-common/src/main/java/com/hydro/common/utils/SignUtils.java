package com.hydro.common.utils;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

/**
 * 国密 SM2 数字签名工具
 * 用于扫码交接、电子回单等场景的签名防伪校验
 */
public class SignUtils {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private static final String ALGORITHM = "SM2";
    private static final String SIGNATURE_ALGORITHM = "SM3withSM2";
    private static final String CURVE_NAME = "sm2p256v1";

    /**
     * 生成 SM2 密钥对
     * @return [privateKey, publicKey] Base64 编码的密钥
     */
    public static String[] generateKeyPair() throws Exception {
        KeyPairGenerator kg = KeyPairGenerator.getInstance(ALGORITHM, BouncyCastleProvider.PROVIDER_NAME);
        kg.initialize(new ECGenParameterSpec(CURVE_NAME));
        KeyPair kp = kg.generateKeyPair();
        return new String[]{
                Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded()),
                Base64.getEncoder().encodeToString(kp.getPublic().getEncoded())
        };
    }

    /**
     * 使用私钥对数据签名
     * @param privateKeyBase64 Base64 编码的私钥
     * @param data 待签名数据
     * @return Base64 编码的签名值
     */
    public static String sign(String privateKeyBase64, String data) throws Exception {
        byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyBase64);
        KeyFactory kf = KeyFactory.getInstance(ALGORITHM, BouncyCastleProvider.PROVIDER_NAME);
        PrivateKey privateKey = kf.generatePrivate(new java.security.spec.PKCS8EncodedKeySpec(privateKeyBytes));

        Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM, BouncyCastleProvider.PROVIDER_NAME);
        signature.initSign(privateKey);
        signature.update(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(signature.sign());
    }

    /**
     * 使用公钥验证签名
     * @param publicKeyBase64 Base64 编码的公钥
     * @param data 原始数据
     * @param signatureBase64 Base64 编码的签名值
     * @return 签名是否有效
     */
    public static boolean verify(String publicKeyBase64, String data, String signatureBase64) throws Exception {
        byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
        KeyFactory kf = KeyFactory.getInstance(ALGORITHM, BouncyCastleProvider.PROVIDER_NAME);
        PublicKey publicKey = kf.generatePublic(new java.security.spec.X509EncodedKeySpec(publicKeyBytes));

        Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM, BouncyCastleProvider.PROVIDER_NAME);
        signature.initVerify(publicKey);
        signature.update(data.getBytes(StandardCharsets.UTF_8));
        return signature.verify(Base64.getDecoder().decode(signatureBase64));
    }

    /**
     * 扫码交接：验证司机与现场人员的数字签名有效性
     */
    public static boolean verifyHandoverSignature(String qrData, String terminalSign, String publicKey) {
        try {
            return verify(publicKey, qrData, terminalSign);
        } catch (Exception e) {
            return false;
        }
    }
}
