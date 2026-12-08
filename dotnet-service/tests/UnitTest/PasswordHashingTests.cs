using Domain.Identity.Aggregates.UserAggregate;
using Infrastructure.Options;
using Infrastructure.Persistence.Identity;
using Microsoft.AspNetCore.Identity;
using Microsoft.Extensions.Options;

namespace UnitTest;

public class PasswordHashingTests
{
    [Fact]
    public void Argon2id_HashesAndVerifies_WithConfiguredParameters()
    {
        var hasher = CreateHasher(8_192, 2, 1);
        var user = new User { UserName = "test" };

        var hash = hasher.HashPassword(user, "Test@123456");

        Assert.StartsWith("$argon2id$v=19$m=8192,t=2,p=1$", hash);
        Assert.Equal(
            PasswordVerificationResult.Success,
            hasher.VerifyHashedPassword(user, hash, "Test@123456"));
        Assert.Equal(
            PasswordVerificationResult.Failed,
            hasher.VerifyHashedPassword(user, hash, "wrong-password"));
    }

    [Fact]
    public void Argon2id_DefaultOptionsUse19MiB()
    {
        var hasher = CreateHasherFromOptions(new Argon2idPasswordHasherOptions());
        var user = new User { UserName = "test" };

        var hash = hasher.HashPassword(user, "Test@123456");

        Assert.StartsWith("$argon2id$v=19$m=19456,t=2,p=1$", hash);
        Assert.Equal(
            PasswordVerificationResult.Success,
            hasher.VerifyHashedPassword(user, hash, "Test@123456"));
    }

    [Fact]
    public void Argon2id_EncodesTimeCostAndParallelism()
    {
        var hasher = CreateHasher(8_192, 3, 2);
        var user = new User { UserName = "test" };

        var hash = hasher.HashPassword(user, "Test@123456");

        Assert.StartsWith("$argon2id$v=19$m=8192,t=3,p=2$", hash);
        Assert.Equal(
            PasswordVerificationResult.Success,
            hasher.VerifyHashedPassword(user, hash, "Test@123456"));
    }

    [Fact]
    public void Argon2id_RejectsNonArgon2idHash()
    {
        var hasher = CreateHasher(8_192, 2, 1);
        var user = new User { UserName = "test" };

        Assert.Equal(
            PasswordVerificationResult.Failed,
            hasher.VerifyHashedPassword(user, "not-an-argon2id-hash", "Test@123456"));
    }

    [Fact]
    public void Argon2id_RejectsMalformedHash()
    {
        var hasher = CreateHasher(8_192, 2, 1);
        var user = new User { UserName = "test" };

        Assert.Equal(
            PasswordVerificationResult.Failed,
            hasher.VerifyHashedPassword(user, "$argon2id$broken", "Test@123456"));
    }

    private static Argon2idPasswordHasher CreateHasher(
        int memoryCostKib,
        int timeCost,
        int parallelism)
        => CreateHasherFromOptions(new Argon2idPasswordHasherOptions
        {
            MemoryCostKib = memoryCostKib,
            TimeCost = timeCost,
            Parallelism = parallelism
        });

    private static Argon2idPasswordHasher CreateHasherFromOptions(
        Argon2idPasswordHasherOptions options)
        => new(Options.Create(options));
}
