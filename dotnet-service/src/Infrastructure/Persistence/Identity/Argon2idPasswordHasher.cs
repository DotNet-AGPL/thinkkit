using System.Security.Cryptography;
using System.Text;
using Domain.Identity.Aggregates.UserAggregate;
using Infrastructure.Options;
using Isopoh.Cryptography.Argon2;
using Microsoft.AspNetCore.Identity;
using Microsoft.Extensions.Options;
using Argon2Algorithm = Isopoh.Cryptography.Argon2.Argon2;

namespace Infrastructure.Persistence.Identity;

/// <summary>
/// 使用 Argon2id 存储和校验密码。
/// 参数由 <see cref="Argon2idPasswordHasherOptions"/> 提供，默认 19 MiB / t=2 / p=1。
/// </summary>
public sealed class Argon2idPasswordHasher : IPasswordHasher<User>
{
    private const int SaltBytes = 16;
    private const int HashBytes = 32;

    private readonly Argon2idPasswordHasherOptions _options;

    public Argon2idPasswordHasher(IOptions<Argon2idPasswordHasherOptions> options)
    {
        _options = options.Value;
    }

    public string HashPassword(User user, string password)
    {
        var passwordBytes = Encoding.UTF8.GetBytes(password);

        try
        {
            var config = new Argon2Config
            {
                Password = passwordBytes,
                Salt = RandomNumberGenerator.GetBytes(SaltBytes),
                TimeCost = _options.TimeCost,
                MemoryCost = _options.MemoryCostKib,
                Lanes = _options.Parallelism,
                Threads = _options.Parallelism,
                Type = Argon2Type.HybridAddressing,
                Version = Argon2Version.Nineteen,
                HashLength = HashBytes,
                ClearPassword = true
            };

            return Argon2Algorithm.Hash(config);
        }
        finally
        {
            CryptographicOperations.ZeroMemory(passwordBytes);
        }
    }

    public PasswordVerificationResult VerifyHashedPassword(
        User user,
        string hashedPassword,
        string providedPassword)
    {
        if (string.IsNullOrEmpty(hashedPassword) ||
            !hashedPassword.StartsWith("$argon2id$", StringComparison.Ordinal))
        {
            // 只接受 Argon2id 哈希，其他格式一律失败。
            return PasswordVerificationResult.Failed;
        }

        bool verified;

        try
        {
            verified = Argon2Algorithm.Verify(
                hashedPassword,
                providedPassword,
                threads: _options.Parallelism);
        }
        catch (Exception ex) when (ex is not OutOfMemoryException)
        {
            // 损坏/不支持的哈希不应把登录变成 500。
            return PasswordVerificationResult.Failed;
        }

        return verified
            ? PasswordVerificationResult.Success
            : PasswordVerificationResult.Failed;
    }
}
