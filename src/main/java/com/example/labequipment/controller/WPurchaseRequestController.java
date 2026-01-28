package com.example.labequipment.controller;

import cn.dev33.satoken.stp.StpUtil; // 1. 引入 Sa-Token 工具类
import com.example.labequipment.common.result.Result;
import com.example.labequipment.dto.PurchaseRequestApproveDTO;
import com.example.labequipment.dto.PurchaseRequestCreateDTO;
import com.example.labequipment.entity.PurchaseRequest;
import com.example.labequipment.entity.User;
import com.example.labequipment.service.IPurchaseRequestService;
import com.example.labequipment.service.IUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/weixinapi/purchase")
@RequiredArgsConstructor
public class WPurchaseRequestController {

    private final IPurchaseRequestService purchaseRequestService;
    private final IUserService userService;

    /**
     * 提交采购申请
     * 修改点：移除 @RequestHeader，使用 StpUtil 获取 ID
     */
    @PostMapping("/submit")
    public Result<String> submitPurchaseRequest(@RequestBody Map<String, Object> params) {
        // 1. 从前端传递的 JSON 中手动获取 userId (即 applicantId)
        if (!params.containsKey("applicantId") || params.get("applicantId") == null) {
            return Result.error(400, "用户ID不能为空");
        }
        Long userId = Long.valueOf(params.get("applicantId").toString());

        // 2. 获取用户信息
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }

        // 3. 权限拦截：管理员不能提交申请
        if ("admin".equals(user.getRole())) {
            return Result.error(500, "管理员无需提交申请，请直接在设备管理中录入");
        }

        // 4. 业务拦截：必须绑定实验室
        if (user.getLabId() == null) {
            return Result.error(500, "您尚未加入任何实验室，无法发起采购申请");
        }

        // 5. 手动封装 DTO 对象（因为取消了 @Valid，建议简单校验必填项）
        PurchaseRequestCreateDTO dto = new PurchaseRequestCreateDTO();
        try {
            dto.setDeviceName((String) params.get("deviceName"));
            dto.setCategoryId(Long.valueOf(params.get("categoryId").toString()));
            dto.setModel((String) params.get("model"));
            dto.setManufacturer((String) params.get("manufacturer"));
            dto.setNumber(Integer.valueOf(params.getOrDefault("number", 1).toString()));
            dto.setOnePrice(new BigDecimal(params.get("onePrice").toString()));
            dto.setReason((String) params.get("reason"));

            // 简单手动校验必填项
            if (dto.getDeviceName() == null || dto.getOnePrice() == null) {
                return Result.error(400, "设备名称或价格信息缺失");
            }
        } catch (Exception e) {
            return Result.error(400, "参数格式错误：" + e.getMessage());
        }

        // 6. 提交申请
        purchaseRequestService.createPurchaseRequest(dto, userId);

        return Result.success("采购申请提交成功");
    }

    /**
     * 审批采购申请
     * 修改点：移除 @RequestHeader，使用 StpUtil 获取 ID
     */
    @PostMapping("/approve")
    public Result<String> approvePurchaseRequest(@RequestBody Map<String, Object> params) {
        // 1. 手动获取前端传来的 adminId (代替 StpUtil)
        if (!params.containsKey("adminId") || params.get("adminId") == null) {
            return Result.error(400, "管理员ID不能为空");
        }
        Long currentAdminId = Long.valueOf(params.get("adminId").toString());

        // 2. 手动封装 DTO 对象 (保持原有业务调用不变)
        PurchaseRequestApproveDTO dto = new PurchaseRequestApproveDTO();
        try {
            if (!params.containsKey("id") || !params.containsKey("status")) {
                return Result.error(400, "缺少必要的审批参数");
            }
            dto.setId(Long.valueOf(params.get("id").toString()));
            dto.setStatus(params.get("status").toString());

            if (!"approved".equals(dto.getStatus()) && !"rejected".equals(dto.getStatus())) {
                return Result.error(400, "审批状态不合法");
            }
        } catch (Exception e) {
            return Result.error(400, "参数解析异常");
        }

        purchaseRequestService.approvePurchaseRequest(dto, currentAdminId);

        return Result.success("审批操作成功");
    }

    /**
     * 获取采购申请列表
     */

    // 🔴 新增 1：获取采购申请列表（支持按状态筛选，如 ?status=pending）
    @GetMapping("/list")
    public Result<List<PurchaseRequest>> listPurchaseRequests(@RequestParam(required = false) String status) {
        // 这里假设你的 Service 有 list 方法，如果没有，可以用 MyBatis-Plus 的简单查询
        // 比如: return Result.success(purchaseRequestService.list());
        // 为了严谨，建议在 Service 里写一个 list(String status) 方法
        return Result.success(purchaseRequestService.listPurchaseRequests(status));
    }
    @GetMapping("/my")
    public Result<List<PurchaseRequest>> getMyPurchaseRequests(@RequestParam("applicantId") Long userId) {
        // 1. 直接使用前端传过来的 userId
        if (userId == null) {
            return Result.error(400, "用户ID不能为空");
        }

        // 2. 调用 Service 查询该用户的申请记录
        List<PurchaseRequest> list = purchaseRequestService.listMyRequests(userId);

        return Result.success(list);
    }

}