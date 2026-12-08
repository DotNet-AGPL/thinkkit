using Application.Audit.OperationConfigs.Dto;
using Application.Audit.Operations.Vo;
using Application.Auth.Dto;
using Domain.Audit.Aggregates.OperationConfigAggregate;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Identity.Aggregates.UserAggregate;

namespace UnitTest;

public class Phase2MappingTests
{
    [Fact]
    public void OperationConfig_MapAndApply_RoundTrips()
    {
        var entity = new OperationConfig
        {
            Id = 5,
            TableName = "biz_order",
            TableComment = "订单表",
            EntityClass = "Domain.Biz.Order",
            InterceptEnabled = true,
            InterceptOperations = "UPDATE,DELETE",
            PkColumn = "Id",
            PkType = "long",
            BizKeyColumn = "OrderNo",
            BizKeyName = "订单号",
            IgnoreColumns = "CreatedAt",
            SensitiveColumns = "Phone",
            ExtConfig = "{}",
            TableSort = 3,
            Code = "CFG001",
            CreateTime = new DateTime(2026, 1, 1)
        };

        var dto = OperationConfigManageDto.ConfigDto.From(entity);

        Assert.Equal(5, dto.Id);
        Assert.Equal("biz_order", dto.TableName);
        Assert.True(dto.InterceptEnabled);

        var target = new OperationConfig { Id = 99, Code = "KEEP", CreateTime = new DateTime(2000, 1, 1) };
        dto.ApplyTo(target);

        Assert.Equal(99, target.Id);
        Assert.Equal("KEEP", target.Code);
        Assert.Equal(new DateTime(2000, 1, 1), target.CreateTime);
        Assert.Equal("biz_order", target.TableName);
        Assert.Equal("订单表", target.TableComment);
        Assert.True(target.InterceptEnabled);
        Assert.Equal("UPDATE,DELETE", target.InterceptOperations);
        Assert.Equal(3, target.TableSort);
    }

    [Fact]
    public void OperationConfig_Apply_NullTableName_BecomesEmpty()
    {
        var dto = new OperationConfigManageDto.ConfigDto { TableName = null, InterceptEnabled = false };
        var target = new OperationConfig { TableName = "old" };

        dto.ApplyTo(target);

        Assert.Equal(string.Empty, target.TableName);
        Assert.False(target.InterceptEnabled);
    }

    [Fact]
    public void OperationLogVo_From_MapsAllFields()
    {
        var log = new OperationLog
        {
            Id = 11,
            OperationType = "UPDATE",
            TargetTable = "biz_order",
            ResponseCode = 200,
            ExecutionTime = 42,
            OperatorCode = "U007",
            ChangeCount = 2,
            CreateTime = new DateTime(2026, 2, 2)
        };

        var vo = OperationLogManageVo.LogVo.From(log);

        Assert.Equal(11, vo.Id);
        Assert.Equal("UPDATE", vo.OperationType);
        Assert.Equal("biz_order", vo.TargetTable);
        Assert.Equal(200, vo.ResponseCode);
        Assert.Equal(42, vo.ExecutionTime);
        Assert.Equal("U007", vo.OperatorCode);
        Assert.Equal(2, vo.ChangeCount);
        Assert.Equal(new DateTime(2026, 2, 2), vo.CreateTime);
    }

    [Fact]
    public void JwtResponse_From_MapsUserAndToken()
    {
        var user = new User
        {
            Id = 7,
            UserName = "alice",
            Code = "U001",
            Nickname = "Alice",
            IsAdmin = true
        };

        var response = JwtResponse.From(user, "jwt-token");

        Assert.Equal("U001", response.UserCode);
        Assert.Equal("alice", response.Username);
        Assert.Equal("Alice", response.Nickname);
        Assert.True(response.IsAdmin);
        Assert.Equal("jwt-token", response.Token);
        Assert.Equal("Bearer", response.Type);
    }
}
