// 通用AJAX设置，自动添加Authorization头
$(document).ready(function() {
    // 设置AJAX全局默认值
    $.ajaxSetup({
        beforeSend: function(xhr) {
            // 从localStorage获取用户信息
            const userInfo = JSON.parse(localStorage.getItem('userInfo'));
            if (userInfo && userInfo.token) {
                // 添加Authorization头
                xhr.setRequestHeader('Authorization', 'Bearer ' + userInfo.token);
            }
        },
        error: function(xhr, status, error) {
            // 如果返回401未授权，跳转到初始界面
            if (xhr.status === 401) {
                window.location.href = '/index.html';
            }
        }
    });
    
    // 统一的退出登录函数
    window.logout = function() {
        // 先调用退出登录API
        $.ajax({
            url: '/api/logout',
            type: 'POST',
            success: function(response) {
                localStorage.removeItem('userInfo');
                window.location.href = '/index.html';
            },
            error: function(xhr, status, error) {
                localStorage.removeItem('userInfo');
                window.location.href = '/index.html';
            }
        });
    };
    
    // 从localStorage获取用户信息并更新页面显示
    try {
        const userInfo = JSON.parse(localStorage.getItem('userInfo') || 'null');
        if (userInfo && userInfo.username) {
            // 更新用户名称
            $('.user-name').text(userInfo.username);
            // 更新欢迎信息中的用户名
            $('#welcomeUsername').text(userInfo.username);
        }
    } catch (error) {
        console.error('获取用户信息失败:', error);
    }
    
    // 深色模式切换
    function initThemeToggle() {
        const themeToggle = $('#themeToggle');
        const themeIcon = $('#themeIcon');
        const html = $('html');
        
        // 检查元素是否存在
        if (!themeToggle.length || !themeIcon.length) {
            return; // 如果没有主题切换元素，直接返回
        }
        
        // 检查用户设备偏好
        const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
        const savedTheme = localStorage.getItem('theme') || (prefersDark ? 'dark' : 'light');
        
        // 应用主题
        function applyTheme(theme) {
            html.attr('data-theme', theme);
            localStorage.setItem('theme', theme);
            if (theme === 'dark') {
                themeIcon.removeClass('fa-moon-o').addClass('fa-sun-o');
            } else {
                themeIcon.removeClass('fa-sun-o').addClass('fa-moon-o');
            }
        }
        
        applyTheme(savedTheme);
        
        // 切换主题
        themeToggle.click(function() {
            const currentTheme = html.attr('data-theme');
            const newTheme = currentTheme === 'dark' ? 'light' : 'dark';
            applyTheme(newTheme);
        });
    }
    
    // 初始化主题切换
    initThemeToggle();
    
    // 更新页面上的系统名
    function updateSystemName() {
        $.ajax({
            url: '/api/admin/system/status',
            type: 'GET',
            dataType: 'json',
            success: function(response) {
                if (response.code === 0) {
                    var systemName = response.data.systemName || 'XX物流管理平台';
                    
                    // 更新页面标题
                    var pageTitle = document.title;
                    if (pageTitle.includes('XX物流管理平台')) {
                        document.title = pageTitle.replace('XX物流管理平台', systemName);
                    }
                    
                    // 更新页面中所有包含"XX物流管理平台"的元素
                    $('body').find('*').each(function() {
                        if ($(this).children().length === 0 && $(this).text().includes('XX物流管理平台')) {
                            $(this).text($(this).text().replace('XX物流管理平台', systemName));
                        }
                    });
                }
            },
            error: function() {
                // 请求失败，不处理
            }
        });
    }
    
    // 调用更新系统名函数
    updateSystemName();
    
    // 省市区联动
    window.initCascadingAddress = function(options) {
        const provinceSel = $(options.province);
        const citySel = $(options.city);
        const districtSel = $(options.district);
        const cityWrapper = options.cityWrapper ? $(options.cityWrapper) : citySel.parent();
        
        if (!provinceSel.length || !citySel.length || !districtSel.length) {
            return;
        }
        
        // 初始化状态
        provinceSel.empty().append('<option value=\"\">请选择省</option>');
        citySel.empty().append('<option value=\"\">请选择市</option>').prop('disabled', true);
        districtSel.empty().append('<option value=\"\">请选择区/县</option>').prop('disabled', true);
        
        $.getJSON('/pcas.json', function(pcas) {
            // 加载省份
            Object.keys(pcas).forEach(function(province) {
                provinceSel.append('<option value=\"' + province + '\">' + province + '</option>');
            });
            
            function isMunicipality(p) {
                return p === '北京' || p === '天津' || p === '上海' || p === '重庆';
            }
            
            provinceSel.off('change').on('change', function() {
                const p = $(this).val();
                citySel.empty().append('<option value=\"\">请选择市</option>').prop('disabled', true);
                districtSel.empty().append('<option value=\"\">请选择区/县</option>').prop('disabled', true);
                
                if (!p) {
                    cityWrapper.show();
                    return;
                }
                
                const citiesObj = pcas[p] || {};
                
                if (isMunicipality(p)) {
                    // 直辖市：隐藏市级下拉，直接填充区县
                    cityWrapper.hide();
                    const muniCityName = Object.keys(citiesObj)[0] || '';
                    const districts = citiesObj[muniCityName] || [];
                    districtSel.empty().append('<option value=\"\">请选择区/县</option>');
                    districts.forEach(function(d) {
                        districtSel.append('<option value=\"' + d + '\">' + d + '</option>');
                    });
                    districtSel.prop('disabled', false);
                } else {
                    // 普通省：显示市级下拉并填充
                    cityWrapper.show();
                    citySel.empty().append('<option value=\"\">请选择市</option>');
                    Object.keys(citiesObj).forEach(function(city) {
                        citySel.append('<option value=\"' + city + '\">' + city + '</option>');
                    });
                    citySel.prop('disabled', false);
                }
            });
            
            citySel.off('change').on('change', function() {
                const p = provinceSel.val();
                const c = $(this).val();
                districtSel.empty().append('<option value=\"\">请选择区/县</option>').prop('disabled', true);
                if (!p) {
                    citySel.prop('disabled', true);
                    return;
                }
                if (isMunicipality(p)) {
                    // 已在省变更时填充，这里不处理
                    return;
                }
                if (!c) {
                    return;
                }
                const districts = (pcas[p] && pcas[p][c]) ? pcas[p][c] : [];
                districts.forEach(function(d) {
                    districtSel.append('<option value=\"' + d + '\">' + d + '</option>');
                });
                districtSel.prop('disabled', false);
            });
        });
    };
});
