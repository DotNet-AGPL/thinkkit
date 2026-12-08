using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.UserAggregate;

namespace UnitTest;

/// <summary>领域解析规则：枚举解析（大小写不敏感、失败语义）与 UserAgent 派生。</summary>
public class DomainParseTests
{
    [Fact]
    public void Menu_ParseMenuType_CaseInsensitive_And_Unspecified()
    {
        Assert.Equal(Menu.MenuTypeEnum.BUTTON, Menu.ParseMenuType("button"));
        Assert.Equal(Menu.MenuTypeEnum.DIRECTORY, Menu.ParseMenuType("Directory"));
        Assert.Null(Menu.ParseMenuType("bogus"));      // 无法解析 = 未指定（调用方保留原值/取缺省）
        Assert.Null(Menu.ParseMenuType(null));
        Assert.Null(Menu.ParseMenuType(""));
    }

    [Fact]
    public void User_ParseGender_CaseInsensitive_And_Unspecified()
    {
        Assert.Equal(User.GenderEnum.MALE, User.ParseGender("male"));
        Assert.Equal(User.GenderEnum.FEMALE, User.ParseGender("FEMALE"));
        Assert.Null(User.ParseGender("bogus"));
        Assert.Null(User.ParseGender(""));
    }

    [Fact]
    public void UserLoginHistory_ParseDeviceType_ByUserAgent()
    {
        const string iphone = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148";
        const string wechat = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 MicroMessenger/8.0.47";
        const string miniProgram = "Mozilla/5.0 (Linux; Android 13) MiniProgramEnv/Windows";
        const string desktop = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36";

        Assert.Equal(UserLoginHistory.DeviceTypeEnum.MOBILE, UserLoginHistory.ParseDeviceType(iphone));
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.APP, UserLoginHistory.ParseDeviceType(wechat));
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.MINI_PROGRAM, UserLoginHistory.ParseDeviceType(miniProgram));
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.PC, UserLoginHistory.ParseDeviceType(desktop));
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.PC, UserLoginHistory.ParseDeviceType(null));
    }

    [Fact]
    public void UserLoginHistory_FillFromUserAgent_SetsBrowserOsDevice()
    {
        var history = new UserLoginHistory();

        history.FillFromUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36");

        Assert.Equal("Chrome", history.Browser);
        Assert.Equal("Windows", history.Os);
        Assert.Equal("Windows", history.OperatingSystem);
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.PC, history.DeviceType);

        var blank = new UserLoginHistory();
        blank.FillFromUserAgent(null);
        Assert.Null(blank.Browser);
        Assert.Null(blank.Os);
        Assert.Null(blank.OperatingSystem);
        Assert.Equal(UserLoginHistory.DeviceTypeEnum.PC, blank.DeviceType);   // 缺省 PC
    }
}
